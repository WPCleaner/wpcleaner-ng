package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.image.ImageView;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.api.ApiError;
import org.wpcleaner.api.api.CurrentUserService;
import org.wpcleaner.api.api.edit.Edit;
import org.wpcleaner.api.api.edit.EditQueryByTitle;
import org.wpcleaner.api.api.edit.EditQueryCommon;
import org.wpcleaner.api.api.edit.MockApiEdit;
import org.wpcleaner.api.api.query.meta.tokens.MockApiTokens;
import org.wpcleaner.api.api.query.prop.revisions.MockApiRevisions;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.CheckErrorsPane;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.CheckErrorsToolBar;
import org.wpcleaner.lib.check.server.MockCheckWikiServer;

@GuiSpringBootTest
class PageAnalysisPanelSaveTest extends AbstractPageAnalysisPanelTest {

  private static final String CSRF_TOKEN = "csrf-token+\\";
  private static final Duration MARK_TIMEOUT = Duration.ofSeconds(5);

  @Autowired private CurrentUserService currentUserService;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;
  @Autowired private MockApiRevisions mockApiRevisions;
  @Autowired private MockApiTokens mockApiTokens;
  @Autowired private MockApiEdit mockApiEdit;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @Value("${version.prefix}")
  private String versionPrefix;

  @DisplayName(
      "should save the fixed page with a summary listing the fixed algorithms, and mark them as fixed")
  @Test
  void saveFixedPage() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenPageContent();
    mockApiTokens.givenCsrfToken(WIKI, CSRF_TOKEN);
    mockApiEdit
        .givenEdit(WIKI, createEdit(SUMMARY))
        .willReturn(new Edit(Edit.RESULT_SUCCESS, 1, TITLE, null, null, TIMESTAMP.plusSeconds(60)));
    new MockCheckWikiServer(mediaWikiServer).givenMarkAsFixed(WIKI, 48, TITLE);
    final JavaFxAnalysisWindow analysisWindow = openPage();
    Assertions.assertThat(callOnJavaFx(() -> getSummaryField(analysisWindow).getText()))
        .isEqualTo(SUMMARY);

    // WHEN
    runOnJavaFx(() -> getSaveButton(analysisWindow).fire());

    // THEN
    waitForJavaFx(
        () -> Optional.of(getSummaryField(analysisWindow).getText()).filter(String::isEmpty));
    mediaWikiServer.verify(MARK_TIMEOUT);
  }

  @DisplayName("should display an icon with a tooltip for saving the page")
  @Test
  void displaySaveButton() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenPageContent();

    // WHEN
    final JavaFxAnalysisWindow analysisWindow = openPage();

    // THEN
    final Button button = callOnJavaFx(() -> getSaveButton(analysisWindow));
    Assertions.assertThat(button.getText()).isEmpty();
    Assertions.assertThat(button.getGraphic()).isInstanceOf(ImageView.class);
    Assertions.assertThat(button.getTooltip().getText()).isEqualTo("Save the page");
    final ToolBar toolBar = (ToolBar) button.getParent().getParent();
    Assertions.assertThat(toolBar).isInstanceOf(CheckErrorsToolBar.class);
    Assertions.assertThat(toolBar.getItems())
        .extracting(node -> node.getClass().getSimpleName())
        .containsExactly(
            "Button",
            "Button",
            "Button",
            "Button",
            "Separator",
            "TableOfContentsButton",
            "Separator",
            "CheckWikiDetectionsButton",
            "LinterErrorsButton",
            "BrowserButton",
            "BrowserButton",
            "Separator",
            "PageSaveButton");
    Assertions.assertThat(
            callOnJavaFx(
                () ->
                    lookup(
                        analysisWindow,
                        CheckWikiDetectionsButton.CHECK_WIKI_DETECTIONS_ID,
                        Button.class)))
        .satisfies(
            checkWikiButton -> {
              Assertions.assertThat(checkWikiButton.isDisable()).isFalse();
              Assertions.assertThat(checkWikiButton.getGraphic()).isInstanceOf(ImageView.class);
              Assertions.assertThat(checkWikiButton.getTooltip().getText())
                  .isEqualTo("Retrieve the errors still detected by Check Wiki");
            });
  }

  @DisplayName("should apply automatic fixes and automatic formatting when the page is loaded")
  @Test
  void fixPageWhenLoaded() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    wpcleanerRepository.setConfiguration(
        WIKI,
        new WPCleanerConfiguration(
            Map.of(
                "check_wiki_comment", COMMENT,
                "auto_active", "true",
                "auto_space_around_title", "1"),
            Map.of()));
    AnalysisPageExpectations.givenPageContent(
        mockApiRevisions, WIKI, TITLE, "==Histoire==\n[[Paris]] est une ville.  ", TIMESTAMP);

    // WHEN
    final JavaFxAnalysisWindow analysisWindow = openPage();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> getSummaryField(analysisWindow).getText()))
        .isEqualTo(SUMMARY);
  }

  @DisplayName("should keep the summary written by the user")
  @Test
  void keepUserSummary() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenPageContent();
    final JavaFxAnalysisWindow analysisWindow = openPage();
    runOnJavaFx(() -> getSummaryField(analysisWindow).setText("Mon résumé"));
    runOnJavaFx(() -> getArea(analysisWindow).replaceText(TEXT));
    waitForJavaFx(
        () ->
            find(analysisWindow, CheckErrorsPane.AUTOMATIC_FIXES_ID, Button.class)
                .filter(button -> !button.isDisable()));

    // WHEN
    runOnJavaFx(() -> getAutomaticFixesButton(analysisWindow).fire());

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> getSummaryField(analysisWindow).getText()))
        .isEqualTo("Mon résumé");
  }

  @DisplayName("should report an edit conflict and keep the modifications")
  @Test
  void saveWithEditConflict() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenPageContent();
    mockApiTokens.givenCsrfToken(WIKI, CSRF_TOKEN);
    mockApiEdit
        .givenEdit(WIKI, createEdit(SUMMARY))
        .willReturnErrors(List.of(new ApiError("editconflict", "main", "Edit conflict.")));
    final JavaFxAnalysisWindow analysisWindow = openPage();

    // WHEN
    runOnJavaFx(() -> getSaveButton(analysisWindow).fire());

    // THEN
    Assertions.assertThat(closeAlert(analysisWindow)).contains("editconflict: Edit conflict.");
    Assertions.assertThat(callOnJavaFx(() -> getSummaryField(analysisWindow).getText()))
        .isEqualTo(SUMMARY);
    mediaWikiServer.verify();
  }

  @DisplayName("should not allow saving in demo mode")
  @Test
  void saveInDemoMode() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    currentUserService.logout();
    currentUserService.login(WIKI, USERNAME, true);
    givenConfiguration();
    givenPageContent();

    // WHEN
    final JavaFxAnalysisWindow analysisWindow = openPage();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> getSaveButton(analysisWindow).isDisable())).isTrue();
  }

  private EditQueryByTitle createEdit(final String summary) {
    return new EditQueryByTitle(
        TITLE,
        EditQueryCommon.emptyBuilder()
            .text(FIXED_TEXT)
            .summary("WPCleanerNG v%s - %s".formatted(versionPrefix, summary))
            .baseTimestamp(TIMESTAMP)
            .noCreate(true)
            .token(CSRF_TOKEN)
            .build());
  }

  private static Button getAutomaticFixesButton(final JavaFxAnalysisWindow analysisWindow) {
    return lookup(analysisWindow, CheckErrorsPane.AUTOMATIC_FIXES_ID, Button.class);
  }

  private static Button getSaveButton(final JavaFxAnalysisWindow analysisWindow) {
    return lookup(analysisWindow, PageSaveButton.SAVE_ID, Button.class);
  }

  private static TextField getSummaryField(final JavaFxAnalysisWindow analysisWindow) {
    return lookup(analysisWindow, PageSummaryPane.SUMMARY_ID, TextField.class);
  }
}
