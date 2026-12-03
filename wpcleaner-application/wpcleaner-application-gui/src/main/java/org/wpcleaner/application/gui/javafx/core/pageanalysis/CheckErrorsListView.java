package org.wpcleaner.application.gui.javafx.core.pageanalysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.InteractiveGlobalFix;

public final class CheckErrorsListView extends ListView<CheckAlgorithmErrors> {

  private static final int DOUBLE_CLICK_COUNT = 2;
  private static final double TOOLTIP_MAX_WIDTH = 400;
  private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");
  private static final Map<String, String> HTML_ENTITIES =
      Map.of("amp", "&", "lt", "<", "gt", ">", "quot", "\"", "#39", "'", "nbsp", " ");
  private static final Pattern HTML_ENTITY =
      Pattern.compile("&(" + String.join("|", HTML_ENTITIES.keySet()) + ");");
  private static final String FIXED_STYLE = "-fx-text-fill: #008000;";

  public CheckErrorsListView(
      final Consumer<CheckAlgorithmErrors> doubleClickAction,
      final Consumer<GlobalFix> globalFixAction,
      final Consumer<CheckAlgorithm> interactiveGlobalFixAction) {
    super();
    setCellFactory(_ -> createCell(doubleClickAction, globalFixAction, interactiveGlobalFixAction));
  }

  private static ListCell<CheckAlgorithmErrors> createCell(
      final Consumer<CheckAlgorithmErrors> doubleClickAction,
      final Consumer<GlobalFix> globalFixAction,
      final Consumer<CheckAlgorithm> interactiveGlobalFixAction) {
    final ListCell<CheckAlgorithmErrors> cell =
        new CheckAlgorithmErrorsCell(globalFixAction, interactiveGlobalFixAction);
    cell.setOnMouseClicked(event -> handleCellMouseClicked(event, cell, doubleClickAction));
    return cell;
  }

  private static void handleCellMouseClicked(
      final MouseEvent event,
      final ListCell<CheckAlgorithmErrors> cell,
      final Consumer<CheckAlgorithmErrors> doubleClickAction) {
    final CheckAlgorithmErrors item = cell.getItem();
    if (event.getButton() == MouseButton.PRIMARY
        && event.getClickCount() == DOUBLE_CLICK_COUNT
        && item != null) {
      doubleClickAction.accept(item);
    }
  }

  private static final class CheckAlgorithmErrorsCell extends ListCell<CheckAlgorithmErrors> {

    private final Consumer<GlobalFix> globalFixAction;
    private final Consumer<CheckAlgorithm> interactiveGlobalFixAction;

    private CheckAlgorithmErrorsCell(
        final Consumer<GlobalFix> globalFixAction,
        final Consumer<CheckAlgorithm> interactiveGlobalFixAction) {
      super();
      this.globalFixAction = globalFixAction;
      this.interactiveGlobalFixAction = interactiveGlobalFixAction;
    }

    @Override
    protected void updateItem(@Nullable final CheckAlgorithmErrors item, final boolean empty) {
      super.updateItem(item, empty);
      if (empty || item == null) {
        setText(null);
        setStyle("");
        setTooltip(null);
        setContextMenu(null);
      } else {
        setText(createText(item));
        setStyle(item.realErrors().isEmpty() ? FIXED_STYLE : "");
        setTooltip(
            Optional.ofNullable(item.description())
                .map(CheckAlgorithmErrorsCell::createTooltip)
                .orElse(null));
        final List<MenuItem> menuItems = createMenuItems(item.algorithm());
        setContextMenu(
            menuItems.isEmpty() ? null : new ContextMenu(menuItems.toArray(MenuItem[]::new)));
      }
    }

    private List<MenuItem> createMenuItems(final CheckAlgorithm algorithm) {
      return Stream.concat(
              algorithm.globalFixes().stream().map(this::createMenuItem),
              algorithm.interactiveGlobalFixes().stream()
                  .map(interactiveGlobalFix -> createMenuItem(algorithm, interactiveGlobalFix)))
          .toList();
    }

    private MenuItem createMenuItem(final GlobalFix globalFix) {
      final MenuItem item = new MenuItem(globalFix.label());
      item.setOnAction(_ -> globalFixAction.accept(globalFix));
      return item;
    }

    private MenuItem createMenuItem(
        final CheckAlgorithm algorithm, final InteractiveGlobalFix interactiveGlobalFix) {
      final MenuItem item = new MenuItem(interactiveGlobalFix.label());
      item.setOnAction(_ -> interactiveGlobalFixAction.accept(algorithm));
      return item;
    }

    private static Tooltip createTooltip(final String description) {
      final Tooltip tooltip = new Tooltip(toPlainText(description));
      tooltip.setWrapText(true);
      tooltip.setMaxWidth(TOOLTIP_MAX_WIDTH);
      return tooltip;
    }

    private static String toPlainText(final String html) {
      return HTML_ENTITY
          .matcher(HTML_TAG.matcher(html).replaceAll(""))
          .replaceAll(entity -> Matcher.quoteReplacement(HTML_ENTITIES.get(entity.group(1))));
    }

    private static String createText(final CheckAlgorithmErrors item) {
      final String name = item.name();
      final int errorsCount = item.realErrors().size();
      return errorsCount > 1 ? "%s (%d)".formatted(name, errorsCount) : name;
    }
  }
}
