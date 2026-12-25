package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.wpcleaner.api.analysis.table.TableCaption;
import org.wpcleaner.api.analysis.table.TableCell;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.table.TableRow;
import org.wpcleaner.api.analysis.tag.TagAttribute;

class PageAnalysisTableTest {

  @DisplayName("should analyze table with caption, header cells, rows and cell attributes")
  @Test
  void analyzeTable() {
    // GIVEN
    final String text =
        "{| class=\"wikitable\"\n|+ Caption\n! A !! B\n|-\n| a || style=\"x\" | b\n|}";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getTables())
        .containsExactly(
            new TableElement(
                0,
                text.length(),
                List.of(new TagAttribute(3, 20, "class", "wikitable", 10)),
                new TableCaption(21, 31, 23, List.of(), "Caption"),
                List.of(
                    new TableRow(
                        32,
                        40,
                        List.of(),
                        List.of(
                            new TableCell(32, 36, 33, true, List.of(), "A"),
                            new TableCell(36, 40, 38, true, List.of(), "B"))),
                    new TableRow(
                        41,
                        64,
                        List.of(),
                        List.of(
                            new TableCell(44, 48, 45, false, List.of(), "a"),
                            new TableCell(
                                48,
                                64,
                                62,
                                false,
                                List.of(new TagAttribute(51, 60, "style", "x", 58)),
                                "b"))))));
  }

  @DisplayName("should give the cells of all rows of a table")
  @Test
  void analyzeTableCells() {
    // GIVEN
    final String text = "{|\n! A !! B\n|-\n| a || b\n|}";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getTables().getFirst().cells())
        .extracting(TableCell::content)
        .containsExactly("A", "B", "a", "b");
  }

  @DisplayName("should analyze attributes of table, caption, rows and cells")
  @Test
  void analyzeTableAttributes() {
    // GIVEN
    final String text =
        """
        {| class=wikitable <!-- c --> id=t
        |+ align=left | Caption
        |----- style="color: red"
        ! scope=col | A !! scope="row" | B
        |-
        | a || x=y| b
        |}""";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    final TableElement table = analysis.getTables().getFirst();
    Assertions.assertThat(table.attributes())
        .containsExactly(
            new TagAttribute(3, 18, "class", "wikitable", 9),
            new TagAttribute(30, 34, "id", "t", 33));
    Assertions.assertThat(table.caption())
        .extracting(TableCaption::attributes)
        .isEqualTo(List.of(new TagAttribute(38, 48, "align", "left", 44)));
    Assertions.assertThat(table.rows())
        .extracting(TableRow::attributes)
        .containsExactly(List.of(new TagAttribute(66, 84, "style", "color: red", 73)), List.of());
    Assertions.assertThat(table.rows())
        .flatExtracting(TableRow::cells)
        .extracting(TableCell::attributes)
        .containsExactly(
            List.of(new TagAttribute(87, 96, "scope", "col", 93)),
            List.of(new TagAttribute(104, 115, "scope", "row", 111)),
            List.of(),
            List.of(new TagAttribute(130, 133, "x", "y", 132)));
  }

  @DisplayName("should stop attributes at the line end and at the attributes separator")
  @Test
  void analyzeTableAttributesBounds() {
    // GIVEN
    final String text = "{| x=\n| a=\"b | c\n|}";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    final TableElement table = analysis.getTables().getFirst();
    Assertions.assertThat(table.attributes()).containsExactly(new TagAttribute(3, 5, "x", "", 5));
    Assertions.assertThat(table.rows().getFirst().cells().getFirst().attributes())
        .containsExactly(new TagAttribute(8, 13, "a", "b ", 11));
  }

  @DisplayName("should analyze nested table inside a multi-line cell")
  @Test
  void analyzeNestedTable() {
    // GIVEN
    final String text = "{|\n| a\nb\n{|\n| c\n|}\n| d\n|}";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getTables())
        .containsExactly(
            new TableElement(
                0,
                text.length(),
                List.of(),
                null,
                List.of(
                    new TableRow(
                        3,
                        22,
                        List.of(),
                        List.of(
                            new TableCell(3, 18, 4, false, List.of(), "a\nb\n{|\n| c\n|}"),
                            new TableCell(19, 22, 20, false, List.of(), "d"))))),
            new TableElement(
                9,
                18,
                List.of(),
                null,
                List.of(
                    new TableRow(
                        12,
                        15,
                        List.of(),
                        List.of(new TableCell(12, 15, 13, false, List.of(), "c"))))));
  }

  @DisplayName("should not split cells at pipes inside templates and links")
  @Test
  void analyzeTableWithTemplateAndLink() {
    // GIVEN
    final String text = "{|\n| {{T|a||b}} || [[x|y]]\n|}";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getTables().getFirst().rows())
        .containsExactly(
            new TableRow(
                3,
                26,
                List.of(),
                List.of(
                    new TableCell(3, 16, 4, false, List.of(), "{{T|a||b}}"),
                    new TableCell(16, 26, 18, false, List.of(), "[[x|y]]"))));
  }

  @DisplayName("should analyze unclosed table inside a tag")
  @Test
  void analyzeUnclosedTableInsideTag() {
    // GIVEN
    final String text = "<ref>\n{|\n| a\n</ref>";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getTables())
        .containsExactly(
            new TableElement(
                6,
                12,
                List.of(),
                null,
                List.of(
                    new TableRow(
                        9,
                        12,
                        List.of(),
                        List.of(new TableCell(9, 12, 10, false, List.of(), "a"))))));
  }

  @DisplayName("should analyze indented table and ignore table syntax outside tables")
  @Test
  void analyzeIndentedTable() {
    // GIVEN
    final String text = "| a\n|}\n: {|\n|}";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getTables())
        .containsExactly(new TableElement(9, text.length(), List.of(), null, List.of()));
  }
}
