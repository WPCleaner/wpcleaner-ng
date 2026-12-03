package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javafx.scene.control.ComboBox;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.api.query.prop.langlinks.Langlink;
import org.wpcleaner.api.api.query.prop.langlinks.LanglinksQuery;
import org.wpcleaner.api.api.query.prop.langlinks.MockApiLanglinks;
import org.wpcleaner.api.api.query.prop.langlinks.Page;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.interwiki.InterwikiRepository;
import org.wpcleaner.api.repository.protocol.Protocol;
import org.wpcleaner.api.repository.protocol.ProtocolRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisArea;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisCheckPaneFactory;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@GuiSpringBootTest
class PageAnalysisPanelLanguageLinksTest extends AbstractPageAnalysisPanelTest {

  private static final String LINK = "[https://en.wikipedia.org/wiki/London London]";
  private static final String LINK_TEXT = "== Histoire ==\nParis est jumelée avec " + LINK + ".";
  private static final WikiDefinition ENGLISH_WIKI = WikipediaDefinitions.EN;

  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private MockApiLanglinks mockApiLanglinks;
  @Autowired private InterwikiRepository interwikiRepository;
  @Autowired private ProtocolRepository protocolRepository;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @DisplayName("should check the language links and replace the link with the chosen internal link")
  @Test
  void checkLanguageLinks() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenLinkPage();
    givenLanguageLinks(List.of(new Langlink(null, "fr", null, "Londres", null)), false);
    final JavaFxAnalysisWindow analysisWindow = openPage(LINK_TEXT);

    // WHEN
    runOnJavaFx(() -> checkLanguageLinks(analysisWindow));
    final List<String> headers = new ArrayList<>();
    final List<Object> choices = new ArrayList<>();
    final String question =
        answerDialog(
            analysisWindow,
            dialogPane -> {
              headers.add(dialogPane.getHeaderText());
              final ComboBox<?> comboBox = (ComboBox<?>) dialogPane.lookup(".combo-box");
              choices.addAll(comboBox.getItems());
              comboBox.getSelectionModel().select(1);
            });

    // THEN
    Assertions.assertThat(question).isEqualTo("What replacement do you want to use?");
    Assertions.assertThat(choices)
        .containsExactly("[[Londres|London]]", "[[Londres]]", "[[London]]");
    Assertions.assertThat(headers)
        .containsExactly(
            "The page London in \"%s\" has a language link to \"%s\": Londres.\n"
                    .formatted(ENGLISH_WIKI, WIKI)
                + "The page London exists in \"%s\".".formatted(WIKI));
    waitForJavaFx(
        () ->
            find(analysisWindow, PageAnalysisArea.AREA_ID, PageAnalysisArea.class)
                .filter(area -> LINK_TEXT.replace(LINK, "[[Londres]]").equals(area.getText())));
    mediaWikiServer.verify();
  }

  @DisplayName("should inform that no language link was found and keep the text")
  @Test
  void checkMissingLanguageLinks()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenLinkPage();
    givenLanguageLinks(List.of(), true);
    final JavaFxAnalysisWindow analysisWindow = openPage(LINK_TEXT);

    // WHEN
    runOnJavaFx(() -> checkLanguageLinks(analysisWindow));

    // THEN
    Assertions.assertThat(closeAlert(analysisWindow))
        .isEqualTo(
            "The page London in \"%s\" doesn't have a language link to \"%s\".\n"
                    .formatted(ENGLISH_WIKI, WIKI)
                + "The page London doesn't exist in \"%s\".".formatted(WIKI));
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getText()))
        .isEqualTo(LINK_TEXT);
    mediaWikiServer.verify();
  }

  @DisplayName("should report an error while checking the language links and keep the text")
  @Test
  void checkLanguageLinksWithError()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenLinkPage();
    mockApiLanglinks
        .givenRetrieveLanglinksByTitle(
            ENGLISH_WIKI, List.of("London"), LanglinksQuery.emptyBuilder().language("fr").build())
        .willFail();
    final JavaFxAnalysisWindow analysisWindow = openPage(LINK_TEXT);

    // WHEN
    runOnJavaFx(() -> checkLanguageLinks(analysisWindow));

    // THEN
    Assertions.assertThat(closeAlert(analysisWindow)).startsWith("Error checking language links: ");
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getText()))
        .isEqualTo(LINK_TEXT);
    mediaWikiServer.verify();
  }

  @DisplayName("should report an unknown wiki and keep the text")
  @Test
  void checkLanguageLinksOnUnknownWiki()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenLinkPage(
        new Interwiki("xx", true, false, "https://xx.example.org/wiki/$1", "Unknown", null));
    final String text = LINK_TEXT.replace("en.wikipedia.org", "xx.example.org");
    final JavaFxAnalysisWindow analysisWindow = openPage(text);

    // WHEN
    runLaterOnJavaFx(() -> checkLanguageLinks(analysisWindow));

    // THEN
    Assertions.assertThat(closeAlert(analysisWindow))
        .isEqualTo("No known wiki for xx.example.org.");
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getText())).isEqualTo(text);
    mediaWikiServer.verify();
  }

  private void givenLinkPage() {
    givenLinkPage(
        new Interwiki("en", true, false, "https://en.wikipedia.org/wiki/$1", "English", null));
  }

  private void givenLinkPage(final Interwiki interwiki) {
    interwikiRepository.addInterwiki(WIKI, interwiki);
    protocolRepository.addProtocol(WIKI, new Protocol("https://"));
    checkWikiRepository.setConfiguration(
        WIKI, CheckWikiConfiguration.of(Map.of("error_091_prio_frwiki", "3"), Map.of(), "frwiki"));
    givenPageContent(LINK_TEXT.replace("en.wikipedia.org", hostOf(interwiki)));
  }

  private static String hostOf(final Interwiki interwiki) {
    return URI.create(interwiki.url()).getHost();
  }

  private void givenLanguageLinks(final List<Langlink> langlinks, final boolean localMissing) {
    mockApiLanglinks
        .givenRetrieveLanglinksByTitle(
            ENGLISH_WIKI, List.of("London"), LanglinksQuery.emptyBuilder().language("fr").build())
        .willReturn(List.of(new Page(langlinks, false, 0, 1, "London")));
    mockApiLanglinks
        .givenRetrieveLanglinksByTitle(WIKI, List.of("London"), null)
        .willReturn(
            List.of(new Page(List.of(), localMissing, 0, localMissing ? null : 2, "London")));
  }

  private static void checkLanguageLinks(final JavaFxAnalysisWindow analysisWindow) {
    final PageAnalysisArea area = getArea(analysisWindow);
    PageAnalysisCheckPaneFactory.requestContextMenu(area, LINK_TEXT.indexOf(LINK) + 1);
    area.getContextMenu().getItems().stream()
        .filter(item -> "Check language links".equals(item.getText()))
        .findFirst()
        .orElseThrow()
        .fire();
  }
}
