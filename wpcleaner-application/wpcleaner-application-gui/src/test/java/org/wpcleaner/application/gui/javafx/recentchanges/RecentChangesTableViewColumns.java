package org.wpcleaner.application.gui.javafx.recentchanges;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

final class RecentChangesTableViewColumns {

  private RecentChangesTableViewColumns() {}

  @SuppressWarnings("unchecked")
  static <S, T> TableColumn<S, T> getColumn(final TableView<S> tableView, final int index) {
    return (TableColumn<S, T>) tableView.getColumns().get(index);
  }
}
