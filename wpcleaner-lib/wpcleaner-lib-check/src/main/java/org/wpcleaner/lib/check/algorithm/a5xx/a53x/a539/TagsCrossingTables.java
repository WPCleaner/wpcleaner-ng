package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

final class TagsCrossingTables {

  private static final String TABLE_END = "|}";

  private final Page page;
  private final List<TableElement> tables;

  TagsCrossingTables(final Page page) {
    this.page = page;
    this.tables = page.analysis().getTables();
  }

  Optional<CheckError> analyze(final CompleteTagElement tag) {
    return tables.stream()
        .filter(table -> table.contains(tag.begin()))
        .reduce((outer, inner) -> inner)
        .filter(table -> isClosedJustAfter(tag, table) && startsInLastCell(tag, table))
        .map(table -> createError(tag, table));
  }

  private boolean isClosedJustAfter(final CompleteTagElement tag, final TableElement table) {
    return table.end() <= tag.contentEnd()
        && page.text().startsWith(TABLE_END, table.end() - TABLE_END.length())
        && page.containsOnly(table.end(), tag.contentEnd(), SkippedCharacters.SPACES_AND_NEW_LINES);
  }

  private static boolean startsInLastCell(final CompleteTagElement tag, final TableElement table) {
    return !table.rows().isEmpty()
        && !table.rows().getLast().cells().isEmpty()
        && table.rows().getLast().cells().getLast().contentBegin() <= tag.begin();
  }

  private CheckError createError(final CompleteTagElement tag, final TableElement table) {
    final String text = page.text();
    final int closingBegin = tag.contentEnd();
    final int cellTextEnd =
        SkippedCharacters.SPACES_AND_NEW_LINES.backward(
            text, tag.contentBegin(), table.end() - TABLE_END.length());
    final String replacement =
        text.substring(closingBegin, tag.end()) + text.substring(cellTextEnd, closingBegin);
    return new CheckError(
        CheckAlgorithm539.ERROR_NUMBER,
        cellTextEnd,
        tag.end(),
        List.of(new Replacement(replacement, false)));
  }
}
