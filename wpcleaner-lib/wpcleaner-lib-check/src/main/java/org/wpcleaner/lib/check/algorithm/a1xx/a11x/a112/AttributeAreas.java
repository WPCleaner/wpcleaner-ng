package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.table.TableCell;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.table.TableRow;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;

final class AttributeAreas {

  private static final Set<String> TAGS_WITH_GENERATED_IDS = Set.of("center", "div", "small");
  private static final List<String> TWO_CHARACTER_CELL_STARTS = List.of("||", "!!", "|+");
  private static final String TABLE_START = "{|";
  private static final String ROW_START = "|-";
  private static final char NEW_LINE = '\n';

  private AttributeAreas() {}

  static Stream<AttributeArea> find(final PageAnalysis analysis) {
    return Stream.concat(
        analysis.getTags().stream()
            .filter(tag -> tag.kind() != TagKind.END)
            .map(AttributeAreas::tagArea),
        analysis.getTables().stream().flatMap(table -> tableAreas(analysis.getText(), table)));
  }

  private static AttributeArea tagArea(final TagElement tag) {
    final int begin = tag.begin() + 1 + tag.name().length();
    final int end = tag.end() - (tag.kind() == TagKind.SELF_CLOSING ? 2 : 1);
    return new AttributeArea(
        begin, end, end, TAGS_WITH_GENERATED_IDS.contains(tag.normalizedName()), tag.attributes());
  }

  private static Stream<AttributeArea> tableAreas(final String text, final TableElement table) {
    final int tableBegin = table.begin() + TABLE_START.length();
    final Stream<AttributeArea> tableArea =
        Stream.of(lineArea(tableBegin, lineEnd(text, tableBegin), table.attributes()));
    final Stream<AttributeArea> captionArea =
        Stream.ofNullable(table.caption())
            .map(
                caption ->
                    cellArea(text, caption.begin(), caption.contentBegin(), caption.attributes()));
    final Stream<AttributeArea> rowAreas =
        table.rows().stream().flatMap(row -> rowAreas(text, row));
    return Stream.concat(Stream.concat(tableArea, captionArea), rowAreas);
  }

  private static Stream<AttributeArea> rowAreas(final String text, final TableRow row) {
    final Stream<AttributeArea> cellAreas = row.cells().stream().map(cell -> cellArea(text, cell));
    if (!text.startsWith(ROW_START, row.begin())) {
      return cellAreas;
    }
    final int begin = row.begin() + ROW_START.length();
    return Stream.concat(
        Stream.of(lineArea(begin, lineEnd(text, begin), row.attributes())), cellAreas);
  }

  private static AttributeArea cellArea(final String text, final TableCell cell) {
    return cellArea(text, cell.begin(), cell.contentBegin(), cell.attributes());
  }

  private static AttributeArea cellArea(
      final String text,
      final int cellBegin,
      final int contentBegin,
      final List<TagAttribute> attributes) {
    final int separatorLength =
        TWO_CHARACTER_CELL_STARTS.stream().anyMatch(start -> text.startsWith(start, cellBegin))
            ? 2
            : 1;
    return new AttributeArea(
        cellBegin + separatorLength, contentBegin - 1, contentBegin, true, attributes);
  }

  private static AttributeArea lineArea(
      final int begin, final int end, final List<TagAttribute> attributes) {
    return new AttributeArea(begin, end, end, true, attributes);
  }

  private static int lineEnd(final String text, final int begin) {
    final int lineEnd = text.indexOf(NEW_LINE, begin);
    return lineEnd < 0 ? text.length() : lineEnd;
  }

  record AttributeArea(
      int begin, int end, int removalEnd, boolean generatedIds, List<TagAttribute> attributes) {

    AttributeArea {
      attributes = List.copyOf(attributes);
    }
  }
}
