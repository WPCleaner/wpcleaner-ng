package org.wpcleaner.application.gui.javafx.core.pageanalysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javafx.animation.PauseTransition;
import javafx.scene.control.SplitPane;
import javafx.scene.input.ContextMenuEvent;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisFactory;
import org.wpcleaner.application.gui.javafx.JavaFxImageLoader;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.coloration.PageSyntaxColorizer;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckAlgorithmRegistry;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ErrorReplacement;
import org.wpcleaner.lib.check.GlobalFix;

@SuppressWarnings("PMD.CouplingBetweenObjects")
public final class PageAnalysisCheckPane extends SplitPane {

  private static final Duration ANALYSIS_DELAY = Duration.millis(500);

  private final CheckAlgorithmRegistry algorithmRegistry;
  private final PageAnalysisFactory analysisFactory;
  private final PauseTransition analysisDelay;
  private final CheckErrorsPane errorsPane;
  private final PageAnalysisAreaPane areaPane;
  private final Consumer<String> browseAction;
  @Nullable private PageAnalysis analysis;
  private Runnable analysisListener = () -> {};
  private ExpansionAction expansionAction = (_, _) -> {};
  private LanguageLinkCheckAction languageLinkCheckAction = (_, _) -> {};
  private IntConsumer tableOfContentsAction = _ -> {};
  private Consumer<List<CheckError>> interactiveGlobalFixAction = _ -> {};

  public PageAnalysisCheckPane(
      final PageSyntaxColorizer colorizer,
      final JavaFxImageLoader imageLoader,
      final CheckAlgorithmRegistry algorithmRegistry,
      final PageAnalysisFactory analysisFactory,
      final Consumer<String> browseAction) {
    super();
    this.algorithmRegistry = algorithmRegistry;
    this.analysisFactory = analysisFactory;
    this.analysisDelay = new PauseTransition(ANALYSIS_DELAY);
    this.browseAction = browseAction;
    this.errorsPane =
        new CheckErrorsPane(
            imageLoader,
            this::showErrors,
            this::applyAutomaticFixes,
            this::applyGlobalFix,
            this::applyInteractiveGlobalFix,
            browseAction);
    this.areaPane = new PageAnalysisAreaPane(colorizer, imageLoader);
    initialize();
  }

  private void initialize() {
    getItems().addAll(errorsPane, areaPane);
    setDividerPositions(0.2);
    setResizableWithParent(errorsPane, false);
    final PageAnalysisArea area = getArea();
    analysisDelay.setOnFinished(_ -> refreshAnalysis());
    area.textProperty().addListener((_, _, _) -> analysisDelay.playFromStart());
    area.addEventFilter(ContextMenuEvent.CONTEXT_MENU_REQUESTED, this::prepareContextMenu);
  }

  public CheckErrorsListView getErrorsListView() {
    return errorsPane.getErrorsListView();
  }

  public PageAnalysisAreaPane getAreaPane() {
    return areaPane;
  }

  public PageAnalysisArea getArea() {
    return areaPane.getArea();
  }

  public void updateAnalysis(final PageAnalysis newAnalysis) {
    analysis = newAnalysis;
    getArea().updateAnalysis(newAnalysis);
    errorsPane.updateErrors(
        algorithmRegistry.getActiveAlgorithms(newAnalysis).stream()
            .map(algorithm -> CheckAlgorithmErrors.of(algorithmRegistry, algorithm, newAnalysis))
            .toList());
    highlightErrors(errorsPane.getSelectedErrors());
    analysisListener.run();
  }

  public void setAnalysisListener(final Runnable listener) {
    analysisListener = listener;
  }

  public void setExpansionAction(final ExpansionAction action) {
    expansionAction = action;
  }

  public void setLanguageLinkCheckAction(final LanguageLinkCheckAction action) {
    languageLinkCheckAction = action;
  }

  public void setTableOfContentsAction(final IntConsumer action) {
    tableOfContentsAction = action;
  }

  public void setInteractiveGlobalFixAction(final Consumer<List<CheckError>> action) {
    interactiveGlobalFixAction = action;
  }

  public void selectAlgorithm(final int algorithmNumber) {
    errorsPane.selectAlgorithm(algorithmNumber);
  }

  public void resetInitialErrors() {
    errorsPane.resetInitialErrors();
  }

  public List<CheckAlgorithm> getFixedAlgorithms() {
    return errorsPane.getFixedAlgorithms();
  }

  public List<CheckAlgorithm> getFullyFixedAlgorithms() {
    return errorsPane.getFullyFixedAlgorithms();
  }

  @Nullable
  public PageAnalysis getAnalysis() {
    return analysis;
  }

  CheckErrorsContextMenu createContextMenu(final int position) {
    refreshAnalysis();
    return new CheckErrorsContextMenu(
        errorsPane.getErrors().stream()
            .map(algorithmErrors -> algorithmErrors.atPosition(position))
            .filter(algorithmErrors -> !algorithmErrors.errors().isEmpty())
            .toList(),
        this::replaceError,
        expansionAction,
        languageLinkCheckAction,
        (error, textInput) ->
            TextInputSuggestionDialog.input(
                getScene().getWindow(), error, textInput, this::replaceError),
        error -> tableOfContentsAction.accept(error.begin()),
        browseAction);
  }

  private void showErrors(@Nullable final CheckAlgorithmErrors selectedErrors) {
    final List<CheckError> errors = highlightErrors(selectedErrors);
    if (!errors.isEmpty()) {
      final CheckError firstError = errors.getFirst();
      final PageAnalysisArea area = getArea();
      area.selectRange(firstError.begin(), firstError.end());
      area.requestFollowCaret();
    }
  }

  private List<CheckError> highlightErrors(@Nullable final CheckAlgorithmErrors selectedErrors) {
    final List<CheckError> errors = selectedErrors == null ? List.of() : selectedErrors.errors();
    areaPane.highlight(errors);
    return errors;
  }

  public void refreshAnalysis() {
    analysisDelay.stop();
    final PageAnalysis currentAnalysis = analysis;
    final String text = getArea().getText();
    if (currentAnalysis != null && !currentAnalysis.getText().equals(text)) {
      updateAnalysis(
          analysisFactory.analysis(currentAnalysis.getWiki(), currentAnalysis.getTitle(), text));
    }
  }

  private void prepareContextMenu(final ContextMenuEvent event) {
    final PageAnalysisArea area = getArea();
    area.setContextMenu(
        area.hit(event.getX(), event.getY()).getCharacterIndex().stream()
            .mapToObj(this::createContextMenu)
            .filter(contextMenu -> !contextMenu.getItems().isEmpty())
            .findFirst()
            .orElse(null));
  }

  public void replaceError(final CheckError error, final String text) {
    getArea().replaceText(error.begin(), error.end(), text);
    refreshAnalysis();
  }

  public void applyAutomaticFixes() {
    refreshAnalysis();
    int limit = getArea().getLength();
    for (final AutomaticFix fix : errorsPane.findAutomaticFixes()) {
      if (fix.error().end() <= limit) {
        getArea().replaceText(fix.error().begin(), fix.error().end(), fix.replacement().text());
        limit = fix.error().begin();
      }
    }
    refreshAnalysis();
  }

  private void applyGlobalFix(final GlobalFix globalFix) {
    refreshAnalysis();
    final PageAnalysis currentAnalysis = analysis;
    if (currentAnalysis != null) {
      replaceDifferences(currentAnalysis.getText(), globalFix.fixedText().apply(currentAnalysis));
      refreshAnalysis();
    }
  }

  private void applyInteractiveGlobalFix(final CheckAlgorithm algorithm) {
    refreshAnalysis();
    interactiveGlobalFixAction.accept(
        errorsPane.getErrors().stream()
            .filter(algorithmErrors -> algorithmErrors.algorithm().equals(algorithm))
            .flatMap(algorithmErrors -> algorithmErrors.realErrors().stream())
            .toList());
  }

  public void replaceErrors(final List<ErrorReplacement> replacements) {
    final String text = getArea().getText();
    replaceDifferences(text, ErrorReplacement.applyAll(text, replacements));
    refreshAnalysis();
  }

  private void replaceDifferences(final String text, final String fixedText) {
    final int prefixLength = commonPrefixLength(text, fixedText);
    final int suffixLength =
        commonSuffixLength(text.substring(prefixLength), fixedText.substring(prefixLength));
    final int end = text.length() - suffixLength;
    final String replacement = fixedText.substring(prefixLength, fixedText.length() - suffixLength);
    final PageAnalysisArea area = getArea();
    final int caret = area.getCaretPosition();
    area.replaceText(prefixLength, end, replacement);
    area.moveTo(
        caret >= end
            ? caret + fixedText.length() - text.length()
            : Math.min(caret, prefixLength + replacement.length()));
  }

  private static int commonPrefixLength(final String first, final String second) {
    final int maxLength = Math.min(first.length(), second.length());
    int length = 0;
    while (length < maxLength && first.charAt(length) == second.charAt(length)) {
      length++;
    }
    return length;
  }

  private static int commonSuffixLength(final String first, final String second) {
    final int maxLength = Math.min(first.length(), second.length());
    int length = 0;
    while (length < maxLength
        && first.charAt(first.length() - 1 - length)
            == second.charAt(second.length() - 1 - length)) {
      length++;
    }
    return length;
  }
}
