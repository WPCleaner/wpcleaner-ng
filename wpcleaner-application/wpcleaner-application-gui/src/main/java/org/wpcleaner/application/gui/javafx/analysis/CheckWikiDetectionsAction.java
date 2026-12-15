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
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisCheckPane;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindow;
import org.wpcleaner.lib.check.server.CheckWikiDetection;

final class CheckWikiDetectionsAction {

  private final JavaFxWindow<?> owner;
  private final JavaFxAnalysisWindowServices services;
  private final String pageName;
  private final PageAnalysisCheckPane checkPane;

  CheckWikiDetectionsAction(
      final JavaFxWindow<?> owner,
      final JavaFxAnalysisWindowServices services,
      final String pageName,
      final PageAnalysisCheckPane checkPane) {
    this.owner = owner;
    this.services = services;
    this.pageName = pageName;
    this.checkPane = checkPane;
  }

  void retrieveCheckWikiDetections() {
    owner.executeAsync(
        new RetrieveCheckWikiDetectionsTask(),
        this::displayCheckWikiDetections,
        this::checkWikiDetectionsWithError);
  }

  private final class RetrieveCheckWikiDetectionsTask
      implements LongRunningTask<List<CheckWikiDetection>> {

    @Override
    public List<CheckWikiDetection> call(final ProgressTracker tracker) {
      try (ProgressStep _ = tracker.start(GT._T("Retrieving errors detected by Check Wiki"))) {
        return services
            .checkWikiServer()
            .retrieveDetections(services.user().getCurrentUser().wiki(), pageName);
      }
    }
  }

  private void displayCheckWikiDetections(final List<CheckWikiDetection> detections) {
    if (detections.isEmpty()) {
      owner.showInformation(
          GT._T("Check Wiki"), null, GT._T("No errors are currently detected by Check Wiki."));
      return;
    }
    new CheckWikiDetectionsWindow(
        services, owner.getStage(), pageName, detections, checkPane.getArea());
  }

  private void checkWikiDetectionsWithError(final Exception e) {
    owner.showWarning(
        GT._T("Check Wiki"),
        GT._T(
            "Error retrieving errors detected by Check Wiki: %s", String.valueOf(e.getMessage())));
  }
}
