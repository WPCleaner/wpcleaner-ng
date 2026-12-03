package org.wpcleaner.application.gui.javafx.core.pageanalysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javafx.beans.value.ChangeListener;
import javafx.scene.control.Button;
import javafx.scene.control.MultipleSelectionModel;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToolBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.application.gui.javafx.JavaFxImageLoader;
import org.wpcleaner.application.gui.javafx.core.control.DefaultStyles;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.image.ImageCollection;
import org.wpcleaner.lib.image.ImageSize;

public final class CheckErrorsPane extends TitledPane {

  public static final String AUTOMATIC_FIXES_ID = "automatic-fixes";
  public static final String ERRORS_ID = "check-errors";
  public static final String LINK_ID = "link";

  private final Button automaticFixesButton;
  private final Button linkButton;
  private final CheckErrorsListView errorsListView;
  private final ChangeListener<CheckAlgorithmErrors> selectionListener;
  private Map<CheckAlgorithm, Integer> initialErrorCounts = Map.of();
  private Set<CheckAlgorithm> initiallyDetectedAlgorithms = Set.of();

  public CheckErrorsPane(
      final JavaFxImageLoader imageLoader,
      final Consumer<@Nullable CheckAlgorithmErrors> showAction,
      final Runnable automaticFixesAction,
      final Consumer<GlobalFix> globalFixAction,
      final Consumer<CheckAlgorithm> interactiveGlobalFixAction,
      final Consumer<String> browseAction) {
    super();
    this.automaticFixesButton = new Button();
    this.linkButton = new Button();
    this.errorsListView =
        new CheckErrorsListView(showAction, globalFixAction, interactiveGlobalFixAction);
    this.selectionListener = (_, _, selectedErrors) -> showAction.accept(selectedErrors);
    initialize(imageLoader, automaticFixesAction, browseAction);
  }

  private void initialize(
      final JavaFxImageLoader imageLoader,
      final Runnable automaticFixesAction,
      final Consumer<String> browseAction) {
    setText(GT._T("Check Wiki errors"));
    setCollapsible(false);
    setMaxHeight(Double.MAX_VALUE);
    automaticFixesButton.setId(AUTOMATIC_FIXES_ID);
    automaticFixesButton.setStyle(DefaultStyles.TOOLBAR_ELEMENT);
    imageLoader
        .getImageView(ImageCollection.AUTOMATIC_FIXES, ImageSize.BUTTON)
        .ifPresent(automaticFixesButton::setGraphic);
    automaticFixesButton.setTooltip(new Tooltip(GT._T("Automatic fixes")));
    automaticFixesButton.setDisable(true);
    automaticFixesButton.setOnAction(_ -> automaticFixesAction.run());
    linkButton.setId(LINK_ID);
    linkButton.setStyle(DefaultStyles.TOOLBAR_ELEMENT);
    imageLoader
        .getImageView(ImageCollection.HELP, ImageSize.BUTTON)
        .ifPresent(linkButton::setGraphic);
    linkButton.setTooltip(new Tooltip(GT._T("Open the page describing the error")));
    linkButton.setDisable(true);
    linkButton.setOnAction(_ -> getSelectedLinkUrl().ifPresent(browseAction));
    errorsListView.setId(ERRORS_ID);
    VBox.setVgrow(errorsListView, Priority.ALWAYS);
    setContent(new VBox(new ToolBar(automaticFixesButton, linkButton), errorsListView));
    errorsListView.getSelectionModel().selectedItemProperty().addListener(selectionListener);
    errorsListView
        .getSelectionModel()
        .selectedItemProperty()
        .addListener((_, _, _) -> linkButton.setDisable(getSelectedLinkUrl().isEmpty()));
  }

  public CheckErrorsListView getErrorsListView() {
    return errorsListView;
  }

  public List<CheckAlgorithmErrors> getErrors() {
    return List.copyOf(errorsListView.getItems());
  }

  public @Nullable CheckAlgorithmErrors getSelectedErrors() {
    return errorsListView.getSelectionModel().getSelectedItem();
  }

  private Optional<String> getSelectedLinkUrl() {
    return Optional.ofNullable(getSelectedErrors()).map(CheckAlgorithmErrors::linkUrl);
  }

  public void updateErrors(final List<CheckAlgorithmErrors> algorithmsErrors) {
    final MultipleSelectionModel<CheckAlgorithmErrors> selectionModel =
        errorsListView.getSelectionModel();
    final Optional<CheckAlgorithmErrors> previousErrors =
        Optional.ofNullable(selectionModel.getSelectedItem());
    final Set<CheckAlgorithm> displayedAlgorithms =
        errorsListView.getItems().stream()
            .map(CheckAlgorithmErrors::algorithm)
            .collect(Collectors.toSet());
    final List<CheckAlgorithmErrors> displayedErrors =
        algorithmsErrors.stream()
            .filter(
                algorithmErrors ->
                    !algorithmErrors.errors().isEmpty()
                        || displayedAlgorithms.contains(algorithmErrors.algorithm()))
            .toList();
    selectionModel.selectedItemProperty().removeListener(selectionListener);
    try {
      errorsListView.getItems().setAll(displayedErrors);
      previousErrors
          .flatMap(
              previous ->
                  displayedErrors.stream()
                      .filter(errors -> errors.algorithm().equals(previous.algorithm()))
                      .findFirst())
          .ifPresent(selectionModel::select);
    } finally {
      selectionModel.selectedItemProperty().addListener(selectionListener);
    }
    automaticFixesButton.setDisable(findAutomaticFixes().isEmpty());
  }

  public void selectAlgorithm(final int algorithmNumber) {
    errorsListView.getItems().stream()
        .filter(algorithmErrors -> algorithmErrors.algorithm().number() == algorithmNumber)
        .findFirst()
        .ifPresent(errorsListView.getSelectionModel()::select);
  }

  public void resetInitialErrors() {
    initialErrorCounts = getErrorCounts();
    initiallyDetectedAlgorithms =
        errorsListView.getItems().stream()
            .filter(algorithmErrors -> !algorithmErrors.errors().isEmpty())
            .map(CheckAlgorithmErrors::algorithm)
            .collect(Collectors.toUnmodifiableSet());
  }

  public List<CheckAlgorithm> getFixedAlgorithms() {
    return getAlgorithms((initialCount, count) -> count < initialCount);
  }

  public List<CheckAlgorithm> getFullyFixedAlgorithms() {
    final Map<CheckAlgorithm, Integer> errorCounts = getErrorCounts();
    return initiallyDetectedAlgorithms.stream()
        .filter(algorithm -> errorCounts.getOrDefault(algorithm, 0) == 0)
        .sorted(Comparator.comparingInt(CheckAlgorithm::number))
        .toList();
  }

  private List<CheckAlgorithm> getAlgorithms(final BiPredicate<Integer, Integer> countsFilter) {
    final Map<CheckAlgorithm, Integer> errorCounts = getErrorCounts();
    return initialErrorCounts.entrySet().stream()
        .filter(
            entry ->
                countsFilter.test(entry.getValue(), errorCounts.getOrDefault(entry.getKey(), 0)))
        .map(Map.Entry::getKey)
        .sorted(Comparator.comparingInt(CheckAlgorithm::number))
        .toList();
  }

  private Map<CheckAlgorithm, Integer> getErrorCounts() {
    return errorsListView.getItems().stream()
        .collect(
            Collectors.toMap(
                CheckAlgorithmErrors::algorithm,
                algorithmErrors -> algorithmErrors.realErrors().size()));
  }

  public List<AutomaticFix> findAutomaticFixes() {
    return errorsListView.getItems().stream()
        .flatMap(algorithmErrors -> algorithmErrors.realErrors().stream())
        .flatMap(
            error ->
                error.replacements().stream()
                    .filter(Replacement::automatic)
                    .findFirst()
                    .map(replacement -> new AutomaticFix(error, replacement))
                    .stream())
        .sorted(Comparator.comparingInt((AutomaticFix fix) -> fix.error().begin()).reversed())
        .toList();
  }
}
