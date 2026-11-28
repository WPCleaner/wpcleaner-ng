package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Objects;
import java.util.Optional;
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
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisCheckPane;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindow;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.LanguageLinkCheck;

final class CheckLanguageLinksAction implements LanguageLinkCheckAction {

  private final JavaFxWindow<?> owner;
  private final JavaFxAnalysisWindowServices services;
  private final PageAnalysisCheckPane checkPane;

  CheckLanguageLinksAction(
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
    if (!text.equals(checkPane.getArea().getText())) {
      owner.showWarning(
          GT._T("Error checking language links"),
          GT._T("The text has been modified while checking the language links."));
      return;
    }
    final LanguageLinkCheck languageLinkCheck = task.languageLinkCheck;
    final String message = createMessage(task, result);
    final List<String> replacements =
        languageLinkCheck.replacements(result.languageLink(), result.localExists());
    if (replacements.isEmpty()) {
      owner.showInformation(languageLinkCheck.label(), null, message);
      return;
    }
    final ChoiceDialog<String> dialog = new ChoiceDialog<>(replacements.getFirst(), replacements);
    dialog.initOwner(owner.getStage());
    dialog.setTitle(languageLinkCheck.label());
    dialog.setHeaderText(message);
    dialog.setContentText(GT._T("What replacement do you want to use?"));
    dialog.showAndWait().ifPresent(replacement -> checkPane.replaceError(error, replacement));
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
