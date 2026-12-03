package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a055;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.table.TableCell;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;

record StrayEndTag(PageAnalysis analysis, TagElement tag) {

  private static final String FORBIDDEN_CHARACTERS = "<>/\n";

  boolean isRemovalAutomatic() {
    return Stream.concat(findTableCell().stream(), findListItem().stream())
        .anyMatch(area -> isAlone(area.begin(), area.end()));
  }

  private Optional<Area> findTableCell() {
    return analysis.getTables().stream()
        .flatMap(table -> table.rows().stream())
        .flatMap(row -> row.cells().stream())
        .filter(cell -> cell.begin() <= tag.begin() && tag.begin() < cell.end())
        .max(Comparator.comparingInt(TableCell::begin))
        .map(cell -> new Area(cell.begin(), cell.end()));
  }

  private Optional<Area> findListItem() {
    return analysis.getListItems().stream()
        .filter(item -> item.begin() <= tag.begin() && tag.begin() < item.end())
        .findFirst()
        .map(item -> new Area(item.begin(), item.end()));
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

  private record Area(int begin, int end) {}
}
