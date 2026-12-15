package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.api.query.prop.langlinks.Langlink;
import org.wpcleaner.api.api.query.prop.langlinks.LanglinksQuery;
import org.wpcleaner.api.api.query.prop.langlinks.Page;
import org.wpcleaner.api.progress.LongRunningTask;
import org.wpcleaner.api.progress.ProgressStep;
import org.wpcleaner.api.progress.ProgressTracker;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.LanguageLinkCheckAction;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisArea;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisCheckPane;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.TextInputSuggestionDialog;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindow;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ErrorReplacement;
import org.wpcleaner.lib.check.LanguageLinkCheck;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TextInput;

final class CheckLanguageLinksAction implements LanguageLinkCheckAction {

  static final String DO_NOT_REPLACE_ID = "do-not-replace";
  private static final String NO_REPLACEMENT = "";

  private final JavaFxWindow<?> owner;
  private final JavaFxAnalysisWindowServices services;
  private final PageAnalysisCheckPane checkPane;

  static void install(
      final JavaFxWindow<?> owner,
      final JavaFxAnalysisWindowServices services,
      final PageAnalysisCheckPane checkPane) {
    final CheckLanguageLinksAction action =
        new CheckLanguageLinksAction(owner, services, checkPane);
    checkPane.setLanguageLinkCheckAction(action);
    checkPane.setInteractiveGlobalFixAction(action::checkAll);
  }

  private CheckLanguageLinksAction(
      final JavaFxWindow<?> owner,
      final JavaFxAnalysisWindowServices services,
      final PageAnalysisCheckPane checkPane) {
    this.owner = owner;
    this.services = services;
    this.checkPane = checkPane;
  }

  @Override
  public void check(final CheckError error, final LanguageLinkCheck languageLinkCheck) {
    final Optional<WikiDefinition> distantWiki = findWiki(languageLinkCheck.host());
    if (distantWiki.isEmpty()) {
      owner.showWarning(
          GT._T("Error checking language links"),
          GT._T("No known wiki for %s.", languageLinkCheck.host()));
      return;
    }
    final String text = checkPane.getArea().getText();
    final LanguageLinksTask task =
        new LanguageLinksTask(
            distantWiki.get(), services.user().getCurrentUser().wiki(), languageLinkCheck);
    owner.executeAsync(
        task, result -> chooseReplacement(error, text, task, result), this::checkWithError);
  }

  private void checkAll(final List<CheckError> errors) {
    new AllLanguageLinksCheck(errors, checkPane.getArea().getText()).checkNext(0);
  }

  private Optional<WikiDefinition> findWiki(final String host) {
    return services.knownDefinitions().getDefinitions().stream()
        .filter(wiki -> host.equals(wiki.mainHost()) || wiki.hosts().contains(host))
        .findFirst();
  }

  private record LanguageLinks(@Nullable String languageLink, boolean localExists) {}

  private final class LanguageLinksTask implements LongRunningTask<LanguageLinks> {

    private final WikiDefinition distantWiki;
    private final WikiDefinition localWiki;
    private final LanguageLinkCheck languageLinkCheck;

    private LanguageLinksTask(
        final WikiDefinition distantWiki,
        final WikiDefinition localWiki,
        final LanguageLinkCheck languageLinkCheck) {
      this.distantWiki = distantWiki;
      this.localWiki = localWiki;
      this.languageLinkCheck = languageLinkCheck;
    }

    @Override
    public LanguageLinks call(final ProgressTracker tracker) {
      try (ProgressStep _ = tracker.start(GT._T("Checking language links"))) {
        final List<Page> distantPages =
            services
                .apiLanglinks()
                .retrieveLanglinksByTitle(
                    distantWiki,
                    List.of(languageLinkCheck.distantTitle()),
                    LanglinksQuery.emptyBuilder().language(localWiki.language()).build());
        final List<Page> localPages =
            services
                .apiLanglinks()
                .retrieveLanglinksByTitle(localWiki, List.of(languageLinkCheck.localTitle()), null);
        return new LanguageLinks(
            distantPages.stream()
                .flatMap(page -> page.langlinks().stream())
                .map(Langlink::title)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null),
            localPages.stream().anyMatch(page -> !page.missing()));
      }
    }
  }

  private void chooseReplacement(
      final CheckError error,
      final String text,
      final LanguageLinksTask task,
      final LanguageLinks result) {
    if (isTextModified(text)) {
      return;
    }
    final LanguageLinkCheck languageLinkCheck = task.languageLinkCheck;
    final List<String> replacements =
        languageLinkCheck.replacements(
            result.languageLink(),
            result.localExists(),
            services.linkTrails().getLinkTrail(task.localWiki));
    if (replacements.isEmpty()) {
      owner.showInformation(languageLinkCheck.label(), null, createMessage(task, result));
      return;
    }
    createDialog(task, result, replacements)
        .showAndWait()
        .ifPresent(replacement -> checkPane.replaceError(error, replacement));
  }

  private boolean isTextModified(final String text) {
    if (text.equals(checkPane.getArea().getText())) {
      return false;
    }
    owner.showWarning(
        GT._T("Error checking language links"),
        GT._T("The text has been modified while checking the language links."));
    return true;
  }

  private ChoiceDialog<String> createDialog(
      final LanguageLinksTask task, final LanguageLinks result, final List<String> replacements) {
    final ChoiceDialog<String> dialog = new ChoiceDialog<>(replacements.getFirst(), replacements);
    dialog.initOwner(owner.getStage());
    dialog.setTitle(task.languageLinkCheck.label());
    dialog.setHeaderText(createMessage(task, result));
    dialog.setContentText(GT._T("What replacement do you want to use?"));
    return dialog;
  }

  private static <T extends Suggestion> Optional<T> findSuggestion(
      final CheckError error, final Class<T> type) {
    return error.suggestions().stream().filter(type::isInstance).map(type::cast).findFirst();
  }

  private final class AllLanguageLinksCheck {

    private final List<CheckError> errors;
    private final String text;
    private final List<ErrorReplacement> replacements = new ArrayList<>();

    private AllLanguageLinksCheck(final List<CheckError> errors, final String text) {
      this.errors = errors;
      this.text = text;
    }

    private void checkNext(final int index) {
      if (index >= errors.size()) {
        finish();
        return;
      }
      final CheckError error = errors.get(index);
      final PageAnalysisArea area = checkPane.getArea();
      area.selectRange(error.begin(), error.end());
      area.requestFollowCaret();
      final Optional<LanguageLinkCheck> languageLinkCheck =
          findSuggestion(error, LanguageLinkCheck.class);
      final Optional<WikiDefinition> distantWiki =
          languageLinkCheck.flatMap(check -> findWiki(check.host()));
      if (languageLinkCheck.isEmpty() || distantWiki.isEmpty()) {
        inputText(error, index);
        return;
      }
      final LanguageLinksTask task =
          new LanguageLinksTask(
              distantWiki.get(), services.user().getCurrentUser().wiki(), languageLinkCheck.get());
      owner.executeAsync(
          task,
          result -> chooseReplacement(error, index, task, result),
          exception -> {
            checkWithError(exception);
            finish();
          });
    }

    private void chooseReplacement(
        final CheckError error,
        final int index,
        final LanguageLinksTask task,
        final LanguageLinks result) {
      if (isTextModified(text)) {
        return;
      }
      final List<String> choices =
          task.languageLinkCheck.replacements(
              result.languageLink(),
              result.localExists(),
              services.linkTrails().getLinkTrail(task.localWiki));
      if (choices.isEmpty()) {
        inputText(error, index);
        return;
      }
      final ChoiceDialog<String> dialog = createDialog(task, result, choices);
      final ButtonType doNotReplace =
          new ButtonType(GT._T("Do not replace"), ButtonBar.ButtonData.OTHER);
      dialog.getDialogPane().getButtonTypes().add(doNotReplace);
      dialog.getDialogPane().lookupButton(doNotReplace).setId(DO_NOT_REPLACE_ID);
      dialog.setResultConverter(
          button -> {
            if (button == ButtonType.OK) {
              return dialog.getSelectedItem();
            }
            return doNotReplace.equals(button) ? NO_REPLACEMENT : null;
          });
      final Optional<String> choice = dialog.showAndWait();
      if (choice.isEmpty()) {
        finish();
        return;
      }
      choice
          .filter(replacement -> !NO_REPLACEMENT.equals(replacement))
          .ifPresent(replacement -> replacements.add(new ErrorReplacement(error, replacement)));
      checkNext(index + 1);
    }

    private void inputText(final CheckError error, final int index) {
      findSuggestion(error, TextInput.class)
          .flatMap(textInput -> TextInputSuggestionDialog.input(owner.getStage(), textInput))
          .ifPresent(replacement -> replacements.add(new ErrorReplacement(error, replacement)));
      checkNext(index + 1);
    }

    private void finish() {
      if (!isTextModified(text) && !replacements.isEmpty()) {
        checkPane.replaceErrors(List.copyOf(replacements));
      }
    }
  }

  private static String createMessage(final LanguageLinksTask task, final LanguageLinks result) {
    final LanguageLinkCheck languageLinkCheck = task.languageLinkCheck;
    final String languageLinkMessage =
        result.languageLink() == null
            ? GT._T(
                "The page %s in \"%s\" doesn't have a language link to \"%s\".",
                languageLinkCheck.distantTitle(), task.distantWiki, task.localWiki)
            : GT._T(
                "The page %s in \"%s\" has a language link to \"%s\": %s.",
                languageLinkCheck.distantTitle(),
                task.distantWiki,
                task.localWiki,
                result.languageLink());
    final String localMessage =
        result.localExists()
            ? GT._T("The page %s exists in \"%s\".", languageLinkCheck.localTitle(), task.localWiki)
            : GT._T(
                "The page %s doesn't exist in \"%s\".",
                languageLinkCheck.localTitle(), task.localWiki);
    return languageLinkMessage + "\n" + localMessage;
  }

  private void checkWithError(final Exception e) {
    owner.showWarning(
        GT._T("Error checking language links"),
        GT._T("Error checking language links: %s", ErrorMessage.of(e)));
  }
}
