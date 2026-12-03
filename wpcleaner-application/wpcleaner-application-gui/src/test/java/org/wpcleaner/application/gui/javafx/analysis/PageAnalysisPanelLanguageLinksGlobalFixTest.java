package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Labeled;
import javafx.scene.control.MenuItem;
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
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.CheckErrorsListView;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.CheckErrorsPane;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisArea;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.TextInputSuggestionDialog;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@GuiSpringBootTest
class PageAnalysisPanelLanguageLinksGlobalFixTest extends AbstractPageAnalysisPanelTest {

  private static final String LONDON = "[[:en:London|Londres]]";
  private static final String ROME = "[[:en:Rome]]";
  private static final String OSLO = "[[:en:Oslo]]";
  private static final String LINKS_TEXT =
      "Paris est jumelée avec " + LONDON + ", " + ROME + " et " + OSLO + ".";

  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private MockApiLanglinks mockApiLanglinks;
  @Autowired private InterwikiRepository interwikiRepository;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @DisplayName(
      "should check each language link in turn and replace the chosen ones at the end, asking for the template when there is no language link")
  @Test
  void checkAllLanguageLinks() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenLinksPage();
    givenLanguageLinks("London", "Londres", false);
    givenLanguageLinks("Rome", "Rome", false);
    givenLanguageLinks("Oslo", null, true);
    final JavaFxAnalysisWindow analysisWindow = openPage(LINKS_TEXT);

    // WHEN
    checkAllLanguageLinks(analysisWindow);
    final List<Object> londonChoices = new ArrayList<>();
    answerDialog(analysisWindow, dialogPane -> londonChoices.addAll(choose(dialogPane, 1)));
    final List<String> selectedRome = new ArrayList<>();
    final List<String> textDuringCheck = new ArrayList<>();
    answerDialog(
        analysisWindow,
        _ -> {
          selectedRome.add(getArea(analysisWindow).getSelectedText());
          textDuringCheck.add(getArea(analysisWindow).getText());
        },
        PageAnalysisPanelLanguageLinksGlobalFixTest::doNotReplace);
    answerDialog(
        analysisWindow,
        dialogPane -> typeText(dialogPane, TextInputSuggestionDialog.VALUE_ID, "Oslo"));

    // THEN
    Assertions.assertThat(londonChoices)
        .containsExactly("[[Londres]]", "[[Londres|London]]", "[[London|Londres]]", "[[London]]");
    Assertions.assertThat(selectedRome).containsExactly(ROME);
    Assertions.assertThat(textDuringCheck).containsExactly(LINKS_TEXT);
    waitForJavaFx(
        () ->
            find(analysisWindow, PageAnalysisArea.AREA_ID, PageAnalysisArea.class)
                .filter(
                    area ->
                        LINKS_TEXT
                            .replace(LONDON, "[[Londres|London]]")
                            .replace(OSLO, "{{Lien|fr=Oslo|lang=en|trad=Oslo|texte=Oslo}}")
                            .equals(area.getText())));
    mediaWikiServer.verify();
  }

  @DisplayName("should stop at the cancel and keep the replacements already chosen")
  @Test
  void cancelCheckAllLanguageLinks()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    givenLinksPage();
    givenLanguageLinks("London", "Londres", false);
    givenLanguageLinks("Rome", "Rome", false);
    final JavaFxAnalysisWindow analysisWindow = openPage(LINKS_TEXT);

    // WHEN
    checkAllLanguageLinks(analysisWindow);
    answerDialog(analysisWindow, _ -> {});
    answerDialog(analysisWindow, _ -> {}, dialogPane -> dialogPane.lookupButton(ButtonType.CANCEL));

    // THEN
    waitForJavaFx(
        () ->
            find(analysisWindow, PageAnalysisArea.AREA_ID, PageAnalysisArea.class)
                .filter(area -> LINKS_TEXT.replace(LONDON, "[[Londres]]").equals(area.getText())));
    mediaWikiServer.verify();
  }

  private void givenLinksPage() {
    interwikiRepository.addInterwiki(
        WIKI,
        new Interwiki("en", true, false, "https://en.wikipedia.org/wiki/$1", "English", null));
    checkWikiRepository.setConfiguration(
        WIKI,
        CheckWikiConfiguration.of(
            Map.of(
                "error_068_prio_frwiki",
                "3",
                "error_068_template_frwiki",
                "Lien|fr|lang|trad|texte"),
            Map.of(),
            "frwiki"));
    givenPageContent(LINKS_TEXT);
  }

  private void givenLanguageLinks(
      final String title, final String languageLink, final boolean localMissing) {
    mockApiLanglinks
        .givenRetrieveLanglinksByTitle(
            WikipediaDefinitions.EN,
            List.of(title),
            LanglinksQuery.emptyBuilder().language("fr").build())
        .willReturn(
            List.of(
                new Page(
                    languageLink == null
                        ? List.of()
                        : List.of(new Langlink(null, "fr", null, languageLink, null)),
                    false,
                    0,
                    1,
                    title)));
    mockApiLanglinks
        .givenRetrieveLanglinksByTitle(WIKI, List.of(title), null)
        .willReturn(List.of(new Page(List.of(), localMissing, 0, localMissing ? null : 2, title)));
  }

  private static List<?> choose(final DialogPane dialogPane, final int index) {
    final ComboBox<?> comboBox = (ComboBox<?>) dialogPane.lookup(".combo-box");
    comboBox.getSelectionModel().select(index);
    return comboBox.getItems();
  }

  private void checkAllLanguageLinks(final JavaFxAnalysisWindow analysisWindow)
      throws InterruptedException, ExecutionException, TimeoutException {
    final MenuItem item =
        waitForJavaFx(
            () ->
                lookup(analysisWindow, CheckErrorsPane.ERRORS_ID, CheckErrorsListView.class)
                    .lookupAll(".list-cell")
                    .stream()
                    .map(Labeled.class::cast)
                    .filter(cell -> Objects.nonNull(cell.getText()))
                    .filter(cell -> Objects.nonNull(cell.getContextMenu()))
                    .findFirst()
                    .map(cell -> cell.getContextMenu().getItems().getFirst()));
    Assertions.assertThat(item.getText()).isEqualTo("Check all language links");
    runOnJavaFx(item::fire);
  }

  private static Node doNotReplace(final DialogPane dialogPane) {
    return dialogPane.lookup("#" + CheckLanguageLinksAction.DO_NOT_REPLACE_ID);
  }
}
