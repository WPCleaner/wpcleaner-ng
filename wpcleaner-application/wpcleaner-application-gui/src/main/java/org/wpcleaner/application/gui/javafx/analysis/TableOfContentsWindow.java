package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.IntStream;
import javafx.animation.PauseTransition;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.title.TitleBuilder;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisArea;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.PageAnalysisCheckPane;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindow;
import org.wpcleaner.lib.image.ImageCollection;
import org.wpcleaner.lib.image.ImageSize;

final class TableOfContentsWindow extends JavaFxWindow<JavaFxAnalysisWindowServices> {

  static final String CURRENT_TITLES_ID = "current-titles";
  static final String NEW_TITLES_ID = "new-titles";
  static final String DECREASE_LEVEL_ID = "decrease-level";
  static final String INCREASE_LEVEL_ID = "increase-level";
  static final String APPLY_ID = "apply";
  static final String CLOSE_ID = "close";

  private static final Duration UPDATE_DELAY = Duration.millis(500);

  private final PageAnalysisCheckPane checkPane;
  private final TableOfContentsTree currentTitles;
  private final TableOfContentsTree newTitles;
  private final Button applyButton;
  private final PauseTransition updateDelay;
  private final ChangeListener<String> textListener;
  private TableOfContents tableOfContents;

  TableOfContentsWindow(
      final JavaFxAnalysisWindowServices services,
      @Nullable final Stage owner,
      final String pageName,
      final PageAnalysisCheckPane checkPane) {
    super(services, owner);
    this.checkPane = checkPane;
    this.currentTitles = new TableOfContentsTree(CURRENT_TITLES_ID, this::getCurrentLabel);
    this.newTitles = new TableOfContentsTree(NEW_TITLES_ID, TableOfContentsWindow::getNewLabel);
    this.applyButton = createApplyButton();
    this.updateDelay = new PauseTransition(UPDATE_DELAY);
    this.textListener = (_, _, _) -> updateDelay.playFromStart();
    this.tableOfContents = TableOfContents.of(List.of());
    stage.setTitle(GT._T("Table of contents of %s", pageName));
    initialize();
    listenToTextChanges();
    updateTitles();
    stage.show();
  }

  @Override
  public String getHelpPage() {
    return "Analysis";
  }

  @Override
  public String getName() {
    return "tableOfContents";
  }

  @Override
  protected Scene createScene() {
    final HBox trees =
        new HBox(
            10,
            createTreePane(GT._T("Current table of contents"), currentTitles),
            createTreePane(GT._T("New table of contents"), newTitles));
    VBox.setVgrow(trees, Priority.ALWAYS);

    final Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    final HBox buttons =
        new HBox(
            10,
            createLevelButton(
                DECREASE_LEVEL_ID, ImageCollection.GO_PREVIOUS, GT._T("Decrease title level"), -1),
            createLevelButton(
                INCREASE_LEVEL_ID, ImageCollection.GO_NEXT, GT._T("Increase title level"), 1),
            spacer,
            applyButton,
            createCloseButton());
    buttons.setAlignment(Pos.CENTER_LEFT);

    final VBox mainContainer = new VBox(10, trees, buttons);
    mainContainer.setPadding(new Insets(15));
    final StackPane root = new StackPane(mainContainer, progressOverlay);
    return new Scene(root, 700, 450);
  }

  private static VBox createTreePane(final String label, final TableOfContentsTree tree) {
    VBox.setVgrow(tree, Priority.ALWAYS);
    final VBox pane = new VBox(5, new Label(label), tree);
    HBox.setHgrow(pane, Priority.ALWAYS);
    return pane;
  }

  private String getCurrentLabel(final TitleElement title) {
    final int newLevel = tableOfContents.getLevel(title);
    final String levels =
        newLevel == title.level() ? Integer.toString(newLevel) : title.level() + " → " + newLevel;
    return "(" + levels + ") " + title.title().strip();
  }

  private static String getNewLabel(final TitleElement title) {
    return title.title().strip();
  }

  private void listenToTextChanges() {
    updateDelay.setOnFinished(_ -> updateTitles());
    checkPane.getArea().textProperty().addListener(textListener);
    stage.addEventHandler(
        WindowEvent.WINDOW_HIDDEN,
        _ -> {
          updateDelay.stop();
          checkPane.getArea().textProperty().removeListener(textListener);
        });
    currentTitles
        .getSelectionModel()
        .selectedItemProperty()
        .addListener(
            (_, _, item) -> {
              if (item != null && item.getValue() != null) {
                selectTitle(item.getValue());
              }
            });
    currentTitles
        .getSelectionModel()
        .getSelectedItems()
        .addListener((ListChangeListener<TreeItem<TitleElement>>) _ -> selectNewTitles());
  }

  private void updateTitles() {
    updateDelay.stop();
    checkPane.refreshAnalysis();
    final PageAnalysis analysis = checkPane.getAnalysis();
    showTableOfContents(
        tableOfContents.update(analysis == null ? List.of() : analysis.getTitles()));
  }

  private void showTableOfContents(final TableOfContents newTableOfContents) {
    final List<Integer> selectedIndexes = getSelectedIndexes();
    tableOfContents = newTableOfContents;
    newTitles.showTitles(newTableOfContents.titles(), newTableOfContents::getLevel);
    currentTitles.showTitles(newTableOfContents.titles(), TitleElement::level);
    currentTitles.selectTitles(selectedIndexes);
    applyButton.setDisable(newTableOfContents.getChangedTitles().isEmpty());
  }

  private List<Integer> getSelectedIndexes() {
    return currentTitles.getSelectedTitles().stream()
        .map(tableOfContents.titles()::indexOf)
        .toList();
  }

  private void selectTitle(final TitleElement title) {
    final PageAnalysisArea area = checkPane.getArea();
    if (title.end() <= area.getLength()) {
      area.selectRange(title.begin(), title.end());
      area.requestFollowCaret();
    }
  }

  void selectTitleAt(final int position) {
    final List<TitleElement> titles = tableOfContents.titles();
    currentTitles.selectTitles(
        IntStream.range(0, titles.size())
            .filter(index -> titles.get(index).begin() == position)
            .boxed()
            .toList());
  }

  private void selectNewTitles() {
    newTitles.selectTitles(getSelectedIndexes());
  }

  private void changeLevel(final int levelChange) {
    showTableOfContents(
        tableOfContents.changeLevel(currentTitles.getSelectedTitles(), levelChange));
  }

  private void applyTableOfContents() {
    updateTitles();
    final PageAnalysisArea area = checkPane.getArea();
    for (final TitleElement title : tableOfContents.getChangedTitles().reversed()) {
      area.replaceText(
          title.begin(), title.end(), TitleBuilder.from(title.level(), title.title()).build());
    }
    updateTitles();
  }

  private Button createLevelButton(
      final String id, final ImageCollection image, final String tooltip, final int levelChange) {
    final Button button = new Button();
    button.setId(id);
    imageLoader.getImageView(image, ImageSize.BUTTON).ifPresent(button::setGraphic);
    button.setTooltip(new Tooltip(tooltip));
    button.setOnAction(_ -> changeLevel(levelChange));
    return button;
  }

  private Button createApplyButton() {
    final Button button = new Button(GT._T("Apply"));
    button.setId(APPLY_ID);
    button.setDefaultButton(true);
    button.setOnAction(_ -> applyTableOfContents());
    return button;
  }

  private Button createCloseButton() {
    final Button closeButton = new Button(GT._T("Close"));
    closeButton.setId(CLOSE_ID);
    closeButton.setCancelButton(true);
    closeButton.setOnAction(_ -> stage.close());
    return closeButton;
  }
}
