package org.wpcleaner.application.gui.javafx.core.pageanalysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.JavaFxTest;

@GuiSpringBootTest
@Import(PageAnalysisCheckPaneFactory.class)
class PageAnalysisCheckPaneGlobalFixTest extends JavaFxTest {

  private static final String TITLE = "Paris";
  private static final String TEXT = "Caf&#233; et &#42; fin";

  @Autowired private PageAnalysisCheckPaneFactory paneFactory;

  @DisplayName("should apply a global fix from the menu of the algorithm, keeping the caret")
  @Test
  void applyGlobalFix() throws ExecutionException, InterruptedException, TimeoutException {
    // GIVEN
    paneFactory.givenCheckWikiConfiguration(Map.of("error_027_prio_frwiki", "3"));
    final PageAnalysisCheckPane pane = createPane(TEXT);
    final List<MenuItem> items =
        callOnJavaFx(
            () -> {
              pane.getArea().moveTo(1);
              return firstCellContextMenu(pane).getItems();
            });

    // WHEN
    runOnJavaFx(items.getFirst()::fire);

    // THEN
    Assertions.assertThat(items).extracting(MenuItem::getText).containsExactly("Replace all");
    Assertions.assertThat(callOnJavaFx(() -> pane.getArea().getText())).isEqualTo("Café et * fin");
    Assertions.assertThat(callOnJavaFx(() -> pane.getArea().getCaretPosition())).isEqualTo(1);
    Assertions.assertThat(pane.getErrorsListView().getItems())
        .singleElement()
        .satisfies(algorithmErrors -> Assertions.assertThat(algorithmErrors.errors()).isEmpty());
  }

  @DisplayName(
      "should apply a global fix to the text modified since the last analysis, keeping the caret at the end")
  @Test
  void applyGlobalFixToModifiedText()
      throws ExecutionException, InterruptedException, TimeoutException {
    // GIVEN
    paneFactory.givenCheckWikiConfiguration(Map.of("error_027_prio_frwiki", "3"));
    final PageAnalysisCheckPane pane = createPane(TEXT);
    final List<MenuItem> items = callOnJavaFx(() -> firstCellContextMenu(pane).getItems());
    runOnJavaFx(
        () -> {
          pane.getArea().appendText(" &#x416; .");
          pane.getArea().moveTo(pane.getArea().getLength());
        });

    // WHEN
    runOnJavaFx(items.getFirst()::fire);

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> pane.getArea().getText()))
        .isEqualTo("Café et * fin Ж .");
    Assertions.assertThat(callOnJavaFx(() -> pane.getArea().getCaretPosition()))
        .isEqualTo("Café et * fin Ж .".length());
  }

  @DisplayName("should move a caret inside the modified text to the end of the modification")
  @Test
  void applyGlobalFixAroundCaret()
      throws ExecutionException, InterruptedException, TimeoutException {
    // GIVEN
    paneFactory.givenCheckWikiConfiguration(Map.of("error_027_prio_frwiki", "3"));
    final PageAnalysisCheckPane pane = createPane(TEXT);
    final List<MenuItem> items =
        callOnJavaFx(
            () -> {
              pane.getArea().moveTo(TEXT.indexOf("42"));
              return firstCellContextMenu(pane).getItems();
            });

    // WHEN
    runOnJavaFx(items.getFirst()::fire);

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> pane.getArea().getCaretPosition()))
        .isEqualTo("Café et *".length());
  }

  @DisplayName("should not display a menu for an algorithm without global fix")
  @Test
  void displayNoMenu() throws ExecutionException, InterruptedException, TimeoutException {
    // GIVEN
    paneFactory.givenCheckWikiConfiguration(Map.of("error_064_prio_frwiki", "3"));
    final PageAnalysisCheckPane pane = createPane("Voir [[Lyon|Lyon]].");

    // WHEN
    final ContextMenu contextMenu = callOnJavaFx(() -> firstCellContextMenu(pane));

    // THEN
    Assertions.assertThat(contextMenu).isNull();
  }

  private PageAnalysisCheckPane createPane(final String text)
      throws ExecutionException, InterruptedException, TimeoutException {
    paneFactory.givenWPCleanerConfiguration(Map.of());
    final PageAnalysisCheckPane pane = callOnJavaFx(paneFactory::createPane);
    runOnJavaFx(() -> pane.updateAnalysis(PageAnalysisTestFactory.createPageAnalysis(TITLE, text)));
    return pane;
  }

  private static ContextMenu firstCellContextMenu(final PageAnalysisCheckPane pane) {
    return PageAnalysisCheckPaneFactory.displayedCells(pane).getFirst().getContextMenu();
  }
}
