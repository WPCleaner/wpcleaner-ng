package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javafx.scene.control.Button;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.rest.lint.MockRestLint;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.lib.check.server.MockCheckWikiServer;

@GuiSpringBootTest
class PageAnalysisPanelDetectionsTest extends AbstractPageAnalysisPanelTest {

  @Autowired private JavaFxAnalysisWindowServices services;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @DisplayName("should open a window with the errors detected by Check Wiki")
  @Test
  void displayCheckWikiDetections()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenPageContent();
    new MockCheckWikiServer(mediaWikiServer)
        .givenDetections(
            WIKI,
            TITLE,
            List.of("+ 48   15     [[Paris]]", "Paris is in whitelist with error: 64"));
    final JavaFxAnalysisWindow analysisWindow = openPage();

    // WHEN
    runOnJavaFx(() -> getCheckWikiDetectionsButton(analysisWindow).fire());

    // THEN
    Assertions.assertThat(
            waitForWindow(services.windowsRegistry(), CheckWikiDetectionsWindow.class)
                .getStage()
                .getOwner())
        .isSameAs(analysisWindow.getStage());
    mediaWikiServer.verify();
  }

  @DisplayName("should inform that Check Wiki detects no error in the page")
  @Test
  void displayNoCheckWikiDetection()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenPageContent();
    new MockCheckWikiServer(mediaWikiServer).givenDetections(WIKI, TITLE, List.of("None"));
    final JavaFxAnalysisWindow analysisWindow = openPage();

    // WHEN
    runOnJavaFx(() -> getCheckWikiDetectionsButton(analysisWindow).fire());

    // THEN
    Assertions.assertThat(closeAlert(analysisWindow))
        .isEqualTo("No errors are currently detected by Check Wiki.");
    mediaWikiServer.verify();
  }

  @DisplayName("should send the current text to Linter and open a window with the declared errors")
  @Test
  void displayLinterErrors() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenPageContent();
    new MockRestLint(mediaWikiServer)
        .givenLint(WIKI, TITLE, FIXED_TEXT)
        .willReturn(
            List.of(
                Map.of("type", "obsolete-tag", "dsr", List.of(0, 18, 8, 9)),
                Map.of("type", "large-tables", "dsr", List.of(0, 18, 0, 0))));
    final JavaFxAnalysisWindow analysisWindow = openPage();

    // WHEN
    runOnJavaFx(() -> getLinterErrorsButton(analysisWindow).fire());

    // THEN
    Assertions.assertThat(
            waitForWindow(services.windowsRegistry(), LinterErrorsWindow.class)
                .getStage()
                .getOwner())
        .isSameAs(analysisWindow.getStage());
    mediaWikiServer.verify();
  }

  @DisplayName("should inform that Linter detects no error declared on the wiki")
  @Test
  void displayNoLinterError() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenPageContent();
    new MockRestLint(mediaWikiServer)
        .givenLint(WIKI, TITLE, FIXED_TEXT)
        .willReturn(List.of(Map.of("type", "large-tables", "dsr", List.of(0, 18, 0, 0))));
    final JavaFxAnalysisWindow analysisWindow = openPage();

    // WHEN
    runOnJavaFx(() -> getLinterErrorsButton(analysisWindow).fire());

    // THEN
    Assertions.assertThat(closeAlert(analysisWindow))
        .isEqualTo("No errors are detected by Linter.");
    mediaWikiServer.verify();
  }

  private static Button getCheckWikiDetectionsButton(final JavaFxAnalysisWindow analysisWindow) {
    return lookup(analysisWindow, CheckWikiDetectionsButton.CHECK_WIKI_DETECTIONS_ID, Button.class);
  }

  private static Button getLinterErrorsButton(final JavaFxAnalysisWindow analysisWindow) {
    return lookup(analysisWindow, LinterErrorsButton.LINTER_ERRORS_ID, Button.class);
  }
}
