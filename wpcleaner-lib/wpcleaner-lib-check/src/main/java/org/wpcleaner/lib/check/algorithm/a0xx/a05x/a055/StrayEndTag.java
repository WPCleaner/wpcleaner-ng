package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a055;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.listitem.ListItemElement;
import org.wpcleaner.api.analysis.table.TableCell;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.lib.check.algorithm.Innermost;

record StrayEndTag(PageAnalysis analysis, TagElement tag) {

  private static final String FORBIDDEN_CHARACTERS = "<>/\n";

  boolean isRemovalAutomatic() {
    return Stream.<Element>concat(findTableCell().stream(), findListItem().stream())
        .anyMatch(area -> isAlone(area.begin(), area.end()));
  }

  private Optional<TableCell> findTableCell() {
    final List<TableCell> cells =
        analysis.getTables().stream()
            .flatMap(table -> table.rows().stream())
            .flatMap(row -> row.cells().stream())
            .toList();
    return Innermost.find(cells, tag.begin());
  }

  private Optional<ListItemElement> findListItem() {
    return analysis.getListItems().stream()
        .filter(item -> item.begin() <= tag.begin() && tag.begin() < item.end())
        .findFirst();
  }

  private boolean isAlone(final int begin, final int end) {
    final String text = analysis.getText();
    for (int index = begin; index < end; index++) {
      if ((index < tag.begin() || index >= tag.end())
          && (text.startsWith(HtmlTagType.SMALL.getNormalizedName(), index)
              || FORBIDDEN_CHARACTERS.indexOf(text.charAt(index)) >= 0)) {
        return false;
      }
    }
    return true;
  }
}
