package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.api.CurrentUserService;
import org.wpcleaner.api.api.query.prop.revisions.MockApiRevisions;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;
import org.wpcleaner.application.base.ApplicationLogin;
import org.wpcleaner.application.gui.javafx.JavaFxTest;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisArea;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

abstract class AbstractPageAnalysisPanelTest extends JavaFxTest {

  static final WikiDefinition WIKI = WikipediaDefinitions.FR;
  static final String USERNAME = "Jane Doe";
  static final String TITLE = "Paris";
  static final String TEXT = "== Histoire ==\n[[Paris]] est une ville.";
  static final String FIXED_TEXT = "== Histoire ==\nParis est une ville.";
  static final Instant TIMESTAMP = Instant.parse("2026-11-01T10:00:00Z");
  static final String COMMENT = "[[P:CS|Correction syntaxique]]";
  static final String SUMMARY = COMMENT + " (Lien vers l’article)";

  @Autowired private CurrentUserService currentUserService;
  @Autowired private ApplicationLogin guiLogin;
  @Autowired private JavaFxAnalysisWindowServices services;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private MockApiRevisions mockApiRevisions;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @Nullable private JavaFxAnalysisWindow window;

  @BeforeEach
  void setUp() {
    currentUserService.logout();
    guiLogin.login(
        WIKI,
        USERNAME,
        ApplicationLogin.LoginData.of(ApplicationLogin.USER_NAMESPACES)
            .withLinterCategories(Map.of("low", List.of("obsolete-tag"))));
    givenConfiguration();
  }

  @AfterEach
  void tearDown() throws InterruptedException, ExecutionException, TimeoutException {
    runOnJavaFx(services.windowsRegistry()::closeAllWindows);
    final JavaFxAnalysisWindow windowToClose = window;
    if (windowToClose != null) {
      runOnJavaFx(() -> windowToClose.getStage().close());
    }
    currentUserService.logout();
    mediaWikiServer.reset();
  }

  void givenConfiguration() {
    wpcleanerRepository.setConfiguration(
        WIKI, new WPCleanerConfiguration(Map.of("check_wiki_comment", COMMENT), Map.of()));
    checkWikiRepository.setConfiguration(
        WIKI,
        CheckWikiConfiguration.of(
            Map.of("error_048_prio_frwiki", "3", "error_048_head_frwiki", "Lien vers l’article"),
            Map.of(),
            "frwiki"));
  }

  void givenPageContent() {
    givenPageContent(TEXT);
  }

  void givenPageContent(final String text) {
    AnalysisPageExpectations.givenPageContent(mockApiRevisions, WIKI, TITLE, text, TIMESTAMP);
  }

  JavaFxAnalysisWindow openPage()
      throws InterruptedException, ExecutionException, TimeoutException {
    return openPage(FIXED_TEXT);
  }

  JavaFxAnalysisWindow openPage(final String expectedText)
      throws InterruptedException, ExecutionException, TimeoutException {
    final JavaFxAnalysisWindow analysisWindow =
        callOnJavaFx(
            () -> {
              final JavaFxAnalysisWindow created = new JavaFxAnalysisWindow(services);
              created.analyze(TITLE);
              return created;
            });
    window = analysisWindow;
    waitForJavaFx(
        () ->
            find(analysisWindow, PageAnalysisArea.AREA_ID, PageAnalysisArea.class)
                .filter(area -> expectedText.equals(area.getText())));
    return analysisWindow;
  }

  static PageAnalysisArea getArea(final JavaFxAnalysisWindow analysisWindow) {
    return lookup(analysisWindow, PageAnalysisArea.AREA_ID, PageAnalysisArea.class);
  }
}
