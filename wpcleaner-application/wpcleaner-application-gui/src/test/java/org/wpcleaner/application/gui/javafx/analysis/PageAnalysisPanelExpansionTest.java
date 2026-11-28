package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.api.ApiError;
import org.wpcleaner.api.api.expandtemplates.MockApiExpandTemplates;
import org.wpcleaner.api.repository.magicword.MagicWordRepository;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisArea;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisCheckPaneFactory;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@GuiSpringBootTest
class PageAnalysisPanelExpansionTest extends AbstractPageAnalysisPanelTest {

  private static final String FUNCTION = "{{#if:x|une}}";
  private static final String FUNCTION_TEXT = "== Histoire ==\nParis est " + FUNCTION + " ville.";
  private static final String EXPANDED_TEXT = "== Histoire ==\nParis est une ville.";

  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private MagicWordRepository magicWordRepository;
  @Autowired private MockApiExpandTemplates mockApiExpandTemplates;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @DisplayName("should expand a parser function and replace it with the expanded text")
  @Test
  void expandFunction() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenFunctionPage();
    ExpandTemplatesExpectations.givenExpandedText(
        mockApiExpandTemplates, WIKI, TITLE, FUNCTION, "une");
    final JavaFxAnalysisWindow analysisWindow = openPage(FUNCTION_TEXT);

    // WHEN
    runOnJavaFx(() -> expand(analysisWindow));

    // THEN
    waitForJavaFx(
        () ->
            find(analysisWindow, PageAnalysisArea.AREA_ID, PageAnalysisArea.class)
                .filter(area -> EXPANDED_TEXT.equals(area.getText())));
    mediaWikiServer.verify();
  }

  @DisplayName("should report an error during the expansion and keep the text")
  @Test
  void expandFunctionWithError() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenFunctionPage();
    ExpandTemplatesExpectations.givenExpansionErrors(
        mockApiExpandTemplates,
        WIKI,
        TITLE,
        FUNCTION,
        List.of(new ApiError("internal_api_error", "main", "Failure.")));
    final JavaFxAnalysisWindow analysisWindow = openPage(FUNCTION_TEXT);

    // WHEN
    runOnJavaFx(() -> expand(analysisWindow));

    // THEN
    Assertions.assertThat(closeAlert(analysisWindow)).contains("internal_api_error: Failure.");
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getText()))
        .isEqualTo(FUNCTION_TEXT);
    mediaWikiServer.verify();
  }

  @DisplayName("should report an expansion without text and keep the text")
  @Test
  void expandFunctionWithoutText()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenFunctionPage();
    ExpandTemplatesExpectations.givenExpandedText(
        mockApiExpandTemplates, WIKI, TITLE, FUNCTION, null);
    final JavaFxAnalysisWindow analysisWindow = openPage(FUNCTION_TEXT);

    // WHEN
    runOnJavaFx(() -> expand(analysisWindow));

    // THEN
    Assertions.assertThat(closeAlert(analysisWindow))
        .isEqualTo("No text returned by the expansion.");
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getText()))
        .isEqualTo(FUNCTION_TEXT);
    mediaWikiServer.verify();
  }

  private void givenFunctionPage() {
    ExpandTemplatesExpectations.givenIfFunction(magicWordRepository, WIKI);
    checkWikiRepository.setConfiguration(
        WIKI, CheckWikiConfiguration.of(Map.of("error_034_prio_frwiki", "3"), Map.of(), "frwiki"));
    givenPageContent(FUNCTION_TEXT);
  }

  private static void expand(final JavaFxAnalysisWindow analysisWindow) {
    final PageAnalysisArea area = getArea(analysisWindow);
    PageAnalysisCheckPaneFactory.requestContextMenu(area, FUNCTION_TEXT.indexOf(FUNCTION) + 1);
    area.getContextMenu().getItems().stream()
        .filter(item -> "Expand".equals(item.getText()))
        .findFirst()
        .orElseThrow()
        .fire();
  }
}
