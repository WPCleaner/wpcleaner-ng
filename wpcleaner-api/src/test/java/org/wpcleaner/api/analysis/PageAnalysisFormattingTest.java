package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingMarkup;
import org.wpcleaner.api.analysis.formatting.FormattingType;

class PageAnalysisFormattingTest {

  @DisplayName("should analyze italic and bold")
  @Test
  void analyzeItalicAndBold() {
    // GIVEN
    final String text = "a ''b'' '''c''' d";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            closed(FormattingType.ITALIC, 2, 4, 5, 7), closed(FormattingType.BOLD, 8, 11, 12, 15));
  }

  @DisplayName("should split five apostrophes between italic and bold")
  @Test
  void analyzeBoldItalic() {
    // GIVEN
    final String text = "'''''a''''' b";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            closed(FormattingType.ITALIC, 0, 2, 9, 11), closed(FormattingType.BOLD, 2, 5, 6, 9));
  }

  @DisplayName("should open bold before italic when italic closes first after five apostrophes")
  @Test
  void analyzeBoldItalicClosingItalicFirst() {
    // GIVEN
    final String text = "'''''a'' b'''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            closed(FormattingType.BOLD, 0, 3, 10, 13), closed(FormattingType.ITALIC, 3, 5, 6, 8));
  }

  @DisplayName("should close italic and bold opened separately with five apostrophes")
  @Test
  void analyzeFiveApostrophesClosingBoth() {
    // GIVEN
    final String text = "'''a ''b''''' c";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            closed(FormattingType.BOLD, 0, 3, 10, 13), closed(FormattingType.ITALIC, 5, 7, 8, 10));
  }

  @DisplayName("should keep a literal apostrophe before bold with four apostrophes")
  @Test
  void analyzeFourApostrophes() {
    // GIVEN
    final String text = "''''a'''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(closed(FormattingType.BOLD, 1, 4, 5, 8));
  }

  @DisplayName("should keep literal apostrophes before bold italic with more than five apostrophes")
  @Test
  void analyzeMoreThanFiveApostrophes() {
    // GIVEN
    final String text = "''''''a'''''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            closed(FormattingType.ITALIC, 1, 3, 10, 12), closed(FormattingType.BOLD, 3, 6, 7, 10));
  }

  @DisplayName("should close formatting automatically at the end of the line")
  @Test
  void analyzeUnclosedFormatting() {
    // GIVEN
    final String text = "''a\n'''b";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            unclosed(FormattingType.ITALIC, 0, 2, 3), unclosed(FormattingType.BOLD, 4, 7, 8));
  }

  @DisplayName("should use bold after a single letter as literal apostrophe and italic")
  @Test
  void analyzeOddBoldAfterSingleLetter() {
    // GIVEN
    final String text = "x a'''b''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(closed(FormattingType.ITALIC, 4, 6, 7, 9));
  }

  @DisplayName("should prefer bold after several letters to bold after a space for odd counts")
  @Test
  void analyzeOddBoldAfterMultipleLetters() {
    // GIVEN
    final String text = "a '''b ab'''c'''d''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            closed(FormattingType.BOLD, 2, 5, 13, 16),
            closed(FormattingType.ITALIC, 10, 12, 17, 19));
  }

  @DisplayName("should use bold after a space for odd counts when no other bold exists")
  @Test
  void analyzeOddBoldAfterSpace() {
    // GIVEN
    final String text = "a ''' b''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(closed(FormattingType.ITALIC, 3, 5, 7, 9));
  }

  @CsvSource(
      delimiter = '|',
      value = {"a'''''|6", "a'''''0|7", "a'''''<!-- c -->|16"})
  @DisplayName("should open bold and italic with five apostrophes followed by no text")
  @ParameterizedTest
  void analyzeFiveApostrophesWithoutText(final String text, final int lineEnd) {
    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            unclosed(FormattingType.BOLD, 1, 4, lineEnd),
            unclosed(FormattingType.ITALIC, 4, 6, lineEnd));
  }

  @DisplayName("should open bold and italic with five apostrophes followed by text")
  @Test
  void analyzeUnclosedBoldItalic() {
    // GIVEN
    final String text = "'''''x";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            unclosed(FormattingType.BOLD, 0, 3, 6), unclosed(FormattingType.ITALIC, 3, 5, 6));
  }

  @DisplayName("should ignore comments inside apostrophes")
  @Test
  void analyzeCommentInsideApostrophes() {
    // GIVEN
    final String text = "'<!-- x -->'a''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(closed(FormattingType.ITALIC, 0, 12, 13, 15));
  }

  @DisplayName("should analyze template parameters separately")
  @Test
  void analyzeTemplate() {
    // GIVEN
    final String text = "''{{t|x''}}''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            closed(FormattingType.ITALIC, 0, 2, 11, 13), unclosed(FormattingType.ITALIC, 7, 9, 9));
  }

  @DisplayName("should analyze tags with wiki content separately")
  @Test
  void analyzeReference() {
    // GIVEN
    final String text = "a''<ref>''b''</ref>";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            unclosed(FormattingType.ITALIC, 1, 3, 19),
            closed(FormattingType.ITALIC, 8, 10, 11, 13));
  }

  @DisplayName("should ignore apostrophes in tags without wiki content")
  @Test
  void analyzeNowiki() {
    // GIVEN
    final String text = "<nowiki>''a''</nowiki>";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings()).isEmpty();
  }

  @DisplayName("should ignore apostrophes in tag attributes")
  @Test
  void analyzeTagAttributes() {
    // GIVEN
    final String text = "''a<span title=\"''\">b</span>''";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(closed(FormattingType.ITALIC, 0, 2, 28, 30));
  }

  @DisplayName("should close formatting at the end of each table cell")
  @Test
  void analyzeTableCells() {
    // GIVEN
    final String text = "{|\n| ''a || b''\n|}";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getFormattings())
        .containsExactly(
            unclosed(FormattingType.ITALIC, 5, 7, 9), unclosed(FormattingType.ITALIC, 13, 15, 15));
  }

  private static FormattingElement closed(
      final FormattingType type,
      final int openingBegin,
      final int openingEnd,
      final int closingBegin,
      final int closingEnd) {
    return new FormattingElement(
        type,
        new FormattingMarkup(openingBegin, openingEnd),
        new FormattingMarkup(closingBegin, closingEnd),
        closingEnd);
  }

  private static FormattingElement unclosed(
      final FormattingType type, final int openingBegin, final int openingEnd, final int end) {
    return new FormattingElement(type, new FormattingMarkup(openingBegin, openingEnd), null, end);
  }
}
