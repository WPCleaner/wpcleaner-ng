package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;
import javafx.scene.control.Button;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisArea;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisCheckPaneFactory;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@GuiSpringBootTest
class PageAnalysisPanelTableOfContentsTest extends AbstractPageAnalysisPanelTest {

  private static final String TOC_TEXT = "== A ==\nx\n=== B ===\ny\n== C ==\nz";
  private static final String SKIPPED_LEVEL_TEXT =
      "== A ==\nx\n==== B ====\ny\n===== D =====\n== C ==\nz";

  @Autowired private JavaFxAnalysisWindowServices services;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @DisplayName("should open a window above the analysis window with the table of contents")
  @Test
  void displayTableOfContents() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxAnalysisWindow analysisWindow = givenPage();

    // WHEN
    final TableOfContentsWindow window = openTableOfContents(analysisWindow);

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> window.getStage().getOwner()))
        .isSameAs(analysisWindow.getStage());
    Assertions.assertThat(callOnJavaFx(() -> window.getStage().getTitle()))
        .isEqualTo("Table of contents of Paris");
    Assertions.assertThat(callOnJavaFx(() -> getCurrentLabels(window)))
        .containsExactly("(2) A", "  (3) B", "(2) C");
    Assertions.assertThat(callOnJavaFx(() -> getNewLabels(window)))
        .containsExactly("A", "  B", "C");
    Assertions.assertThat(
            callOnJavaFx(() -> getButton(window, TableOfContentsWindow.APPLY_ID).isDisabled()))
        .isTrue();
  }

  @DisplayName("should select the title in the text and in the new table of contents")
  @Test
  void selectTitle() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxAnalysisWindow analysisWindow = givenPage();
    final TableOfContentsWindow window = openTableOfContents(analysisWindow);

    // WHEN
    runOnJavaFx(() -> getCurrentTitles(window).getSelectionModel().select(1));

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getSelectedText()))
        .isEqualTo("=== B ===");
    Assertions.assertThat(callOnJavaFx(() -> getSelectedNewTitles(window))).containsExactly("B");
  }

  @DisplayName("should change the level of the selected titles and of their subtitles")
  @Test
  void changeLevels() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxAnalysisWindow analysisWindow = givenPage();
    final TableOfContentsWindow window = openTableOfContents(analysisWindow);

    // WHEN
    runOnJavaFx(
        () -> {
          getCurrentTitles(window).getSelectionModel().selectIndices(0, 1, 2);
          getButton(window, TableOfContentsWindow.DECREASE_LEVEL_ID).fire();
          getCurrentTitles(window).getSelectionModel().clearAndSelect(0);
          getButton(window, TableOfContentsWindow.INCREASE_LEVEL_ID).fire();
        });

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> getCurrentLabels(window)))
        .containsExactly("(2) A", "  (3) B", "(2 → 1) C");
    Assertions.assertThat(callOnJavaFx(() -> getNewLabels(window)))
        .containsExactly("A", "  B", "C");
    Assertions.assertThat(callOnJavaFx(() -> getSelectedNewTitles(window))).containsExactly("A");
    Assertions.assertThat(
            callOnJavaFx(() -> getButton(window, TableOfContentsWindow.APPLY_ID).isDisabled()))
        .isFalse();
  }

  @DisplayName("should refuse a level outside 1 to 6 for the title or one of its subtitles")
  @Test
  void refuseLevels() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxAnalysisWindow analysisWindow = givenPage();
    final TableOfContentsWindow window = openTableOfContents(analysisWindow);

    // WHEN
    runOnJavaFx(
        () -> {
          getCurrentTitles(window).getSelectionModel().select(0);
          for (int count = 0; count < 4; count++) {
            getButton(window, TableOfContentsWindow.INCREASE_LEVEL_ID).fire();
          }
          getCurrentTitles(window).getSelectionModel().clearAndSelect(2);
          for (int count = 0; count < 2; count++) {
            getButton(window, TableOfContentsWindow.DECREASE_LEVEL_ID).fire();
          }
        });

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> getCurrentLabels(window)))
        .containsExactly("(2 → 5) A", "  (3 → 6) B", "(2 → 1) C");
  }

  @DisplayName("should replace the titles with a new level in the text")
  @Test
  void applyLevels() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxAnalysisWindow analysisWindow = givenPage();
    final TableOfContentsWindow window = openTableOfContents(analysisWindow);
    runOnJavaFx(
        () -> {
          getCurrentTitles(window).getSelectionModel().select(0);
          getButton(window, TableOfContentsWindow.INCREASE_LEVEL_ID).fire();
        });

    // WHEN
    runOnJavaFx(() -> getButton(window, TableOfContentsWindow.APPLY_ID).fire());

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getText()))
        .isEqualTo("=== A ===\nx\n==== B ====\ny\n== C ==\nz");
    Assertions.assertThat(callOnJavaFx(() -> getCurrentLabels(window)))
        .containsExactly("(3) A", "  (4) B", "(2) C");
    Assertions.assertThat(
            callOnJavaFx(() -> getButton(window, TableOfContentsWindow.APPLY_ID).isDisabled()))
        .isTrue();
  }

  @DisplayName(
      "should follow the changes of the text, keeping the new levels if the titles are the same")
  @Test
  void followTextChanges() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxAnalysisWindow analysisWindow = givenPage();
    final TableOfContentsWindow window = openTableOfContents(analysisWindow);
    runOnJavaFx(
        () -> {
          getCurrentTitles(window).getSelectionModel().select(2);
          getButton(window, TableOfContentsWindow.INCREASE_LEVEL_ID).fire();
        });
    final PageAnalysisArea area = getArea(analysisWindow);

    // WHEN
    runOnJavaFx(() -> area.insertText(0, "Intro\n"));

    // THEN
    waitForJavaFx(
        () ->
            Optional.of(getCurrentTitles(window).getRoot().getChildren().getFirst().getValue())
                .filter(title -> title.begin() > 0));
    Assertions.assertThat(callOnJavaFx(() -> getCurrentLabels(window)))
        .containsExactly("(2) A", "  (3) B", "(2 → 3) C");
    runOnJavaFx(() -> getButton(window, TableOfContentsWindow.APPLY_ID).fire());
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getText()))
        .isEqualTo("Intro\n== A ==\nx\n=== B ===\ny\n=== C ===\nz");
    runOnJavaFx(() -> area.replaceText(0, 0, "== D ==\n"));
    waitForJavaFx(() -> Optional.of(getCurrentLabels(window)).filter(labels -> labels.size() == 4));
    Assertions.assertThat(callOnJavaFx(() -> getCurrentLabels(window)))
        .containsExactly("(2) D", "(2) A", "  (3) B", "  (3) C");
  }

  @DisplayName("should open the table of contents with the title of the error selected")
  @Test
  void editTableOfContentsFromError()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    checkWikiRepository.setConfiguration(
        WIKI, CheckWikiConfiguration.of(Map.of("error_025_prio_frwiki", "3"), Map.of(), "frwiki"));
    givenPageContent(SKIPPED_LEVEL_TEXT);
    final JavaFxAnalysisWindow analysisWindow = openPage(SKIPPED_LEVEL_TEXT);

    // WHEN
    runOnJavaFx(
        () -> {
          final PageAnalysisArea area = getArea(analysisWindow);
          PageAnalysisCheckPaneFactory.requestContextMenu(area, SKIPPED_LEVEL_TEXT.indexOf('B'));
          area.getContextMenu().getItems().stream()
              .filter(item -> "Edit table of contents".equals(item.getText()))
              .findFirst()
              .orElseThrow()
              .fire();
        });
    final TableOfContentsWindow window =
        waitForWindow(services.windowsRegistry(), TableOfContentsWindow.class);

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> window.getStage().getOwner()))
        .isSameAs(analysisWindow.getStage());
    Assertions.assertThat(callOnJavaFx(() -> getArea(analysisWindow).getSelectedText()))
        .isEqualTo("==== B ====");
    Assertions.assertThat(callOnJavaFx(() -> getSelectedNewTitles(window))).containsExactly("B");
  }

  private JavaFxAnalysisWindow givenPage()
      throws InterruptedException, ExecutionException, TimeoutException {
    givenPageContent(TOC_TEXT);
    return openPage(TOC_TEXT);
  }

  private TableOfContentsWindow openTableOfContents(final JavaFxAnalysisWindow analysisWindow)
      throws InterruptedException, ExecutionException, TimeoutException {
    runOnJavaFx(
        () ->
            lookup(analysisWindow, TableOfContentsButton.TABLE_OF_CONTENTS_ID, Button.class)
                .fire());
    return waitForWindow(services.windowsRegistry(), TableOfContentsWindow.class);
  }

  private static Button getButton(final TableOfContentsWindow window, final String id) {
    return lookup(window, id, Button.class);
  }

  @SuppressWarnings("unchecked")
  private static TreeView<TitleElement> getCurrentTitles(final TableOfContentsWindow window) {
    return lookup(window, TableOfContentsWindow.CURRENT_TITLES_ID, TreeView.class);
  }

  @SuppressWarnings("unchecked")
  private static TreeView<TitleElement> getNewTitles(final TableOfContentsWindow window) {
    return lookup(window, TableOfContentsWindow.NEW_TITLES_ID, TreeView.class);
  }

  private static List<String> getCurrentLabels(final TableOfContentsWindow window) {
    return getLabels(getCurrentTitles(window));
  }

  private static List<String> getNewLabels(final TableOfContentsWindow window) {
    return getLabels(getNewTitles(window));
  }

  private static List<String> getLabels(final TreeView<TitleElement> tree) {
    return IntStream.range(0, tree.getExpandedItemCount())
        .mapToObj(
            row -> {
              final TreeCell<TitleElement> cell = tree.getCellFactory().call(tree);
              cell.updateTreeView(tree);
              cell.updateIndex(row);
              return "  ".repeat(tree.getTreeItemLevel(tree.getTreeItem(row)) - 1) + cell.getText();
            })
        .toList();
  }

  private static List<String> getSelectedNewTitles(final TableOfContentsWindow window) {
    return getNewTitles(window).getSelectionModel().getSelectedItems().stream()
        .map(item -> item.getValue().title().strip())
        .toList();
  }
}
