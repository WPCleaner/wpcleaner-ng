package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.List;
import org.wpcleaner.api.progress.LongRunningTask;
import org.wpcleaner.api.progress.ProgressStep;
import org.wpcleaner.api.progress.ProgressTracker;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisCheckPane;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindow;

final class LinterErrorsAction {

  private final JavaFxWindow<?> owner;
  private final JavaFxAnalysisWindowServices services;
  private final String pageName;
  private final PageAnalysisCheckPane checkPane;

  LinterErrorsAction(
      final JavaFxWindow<?> owner,
      final JavaFxAnalysisWindowServices services,
      final String pageName,
      final PageAnalysisCheckPane checkPane) {
    this.owner = owner;
    this.services = services;
    this.pageName = pageName;
    this.checkPane = checkPane;
  }

  void retrieveLinterErrors() {
    owner.executeAsync(
        new RetrieveLinterErrorsTask(checkPane.getArea().getText()),
        this::displayLinterErrors,
        this::linterErrorsWithError);
  }

  private final class RetrieveLinterErrorsTask implements LongRunningTask<List<LinterError>> {

    private final String text;

    private RetrieveLinterErrorsTask(final String text) {
      this.text = text;
    }

    @Override
    public List<LinterError> call(final ProgressTracker tracker) {
      try (ProgressStep _ = tracker.start(GT._T("Retrieving errors detected by Linter"))) {
        final WikiDefinition wiki = services.user().getCurrentUser().wiki();
        return services.restLint().lint(wiki, pageName, text).stream()
            .flatMap(
                error ->
                    services.linterCategories().findCategory(wiki, error.type()).stream()
                        .map(category -> new LinterError(error, category)))
            .toList();
      }
    }
  }

  private void displayLinterErrors(final List<LinterError> errors) {
    if (errors.isEmpty()) {
      owner.showInformation(GT._T("Linter"), null, GT._T("No errors are detected by Linter."));
      return;
    }
    new LinterErrorsWindow(services, owner.getStage(), pageName, errors, checkPane.getArea());
  }

  private void linterErrorsWithError(final Exception e) {
    owner.showWarning(
        GT._T("Linter"),
        GT._T("Error retrieving errors detected by Linter: %s", String.valueOf(e.getMessage())));
  }
}
