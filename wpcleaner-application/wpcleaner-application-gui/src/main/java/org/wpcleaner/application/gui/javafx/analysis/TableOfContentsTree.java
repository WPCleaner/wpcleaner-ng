package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.title.TitleElement;

final class TableOfContentsTree extends TreeView<TitleElement> {

  TableOfContentsTree(final String id, final Function<TitleElement, String> label) {
    super();
    setId(id);
    setShowRoot(false);
    getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    setCellFactory(_ -> createCell(label));
  }

  private static TreeCell<TitleElement> createCell(final Function<TitleElement, String> label) {
    return new TreeCell<>() {
      @Override
      protected void updateItem(@Nullable final TitleElement title, final boolean empty) {
        super.updateItem(title, empty);
        setText(empty || title == null ? null : label.apply(title));
      }
    };
  }

  void showTitles(final List<TitleElement> titles, final ToIntFunction<TitleElement> level) {
    final TreeItem<TitleElement> root = new TreeItem<>();
    root.setExpanded(true);
    final Deque<TreeItem<TitleElement>> parents = new ArrayDeque<>();
    for (final TitleElement title : titles) {
      while (!parents.isEmpty()
          && level.applyAsInt(parents.getFirst().getValue()) >= level.applyAsInt(title)) {
        parents.removeFirst();
      }
      final TreeItem<TitleElement> item = new TreeItem<>(title);
      item.setExpanded(true);
      (parents.isEmpty() ? root : parents.getFirst()).getChildren().add(item);
      parents.addFirst(item);
    }
    setRoot(root);
  }

  List<TitleElement> getSelectedTitles() {
    return getSelectionModel().getSelectedItems().stream()
        .filter(Objects::nonNull)
        .map(TreeItem::getValue)
        .filter(Objects::nonNull)
        .toList();
  }

  void selectTitles(final List<Integer> titleIndexes) {
    final TreeItem<TitleElement> root = getRoot();
    final List<TreeItem<TitleElement>> items =
        root == null ? List.of() : getDescendants(root).toList();
    getSelectionModel().clearSelection();
    titleIndexes.stream()
        .filter(index -> index >= 0 && index < items.size())
        .forEach(index -> getSelectionModel().select(items.get(index)));
  }

  private static Stream<TreeItem<TitleElement>> getDescendants(final TreeItem<TitleElement> item) {
    return item.getChildren().stream()
        .flatMap(child -> Stream.concat(Stream.of(child), getDescendants(child)));
  }
}
