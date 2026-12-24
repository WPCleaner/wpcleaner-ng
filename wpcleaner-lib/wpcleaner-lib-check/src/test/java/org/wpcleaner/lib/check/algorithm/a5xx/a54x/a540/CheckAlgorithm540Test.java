package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm540Test {

  private static final int ALGORITHM = 540;

  @Autowired private CheckAlgorithm540 algorithm;

  @DisplayName("should not report closed or literal quotes")
  @Test
  void ignoreClosedQuotes() {
    // WHEN THEN
    Assertions.assertThat(analyze("''a'' '''b''' '''''c'''''")).isEmpty();
    Assertions.assertThat(analyze("l'''Étranger'' d'un")).isEmpty();
    Assertions.assertThat(analyze("''a '''b")).isEmpty();
    Assertions.assertThat(analyze("<nowiki>''</nowiki> <!-- '' -->")).isEmpty();
    Assertions.assertThat(analyze("[[f|''g]]''")).isEmpty();
  }

  @DisplayName("should remove automatically quotes followed by nothing")
  @Test
  void removeQuotesAtEnd() {
    // WHEN THEN
    Assertions.assertThat(analyze("a ''[[File:a.jpg]]")).containsExactly(removal(2, 4, true));
    Assertions.assertThat(analyze("a ''")).containsExactly(removal(2, 4, true));
    Assertions.assertThat(analyze("''")).containsExactly(removal(0, 2, true));
    Assertions.assertThat(analyze("== a'' ==")).containsExactly(removal(4, 6, true));
    Assertions.assertThat(analyze("a ''<ref>x</ref> <br/> <!-- c -->"))
        .containsExactly(removal(2, 4, true));
    Assertions.assertThat(analyze("a '' [[Category:c]] __NOTOC__"))
        .containsExactly(removal(2, 4, true));
    Assertions.assertThat(analyze("a ''<ref name=x />")).containsExactly(removal(2, 4, true));
    Assertions.assertThat(analyze("{{x|b=a''}}")).containsExactly(removal(7, 9, true));
    Assertions.assertThat(analyze("a'b ''")).containsExactly(removal(4, 6, true));
    Assertions.assertThat(analyze("[[a|b'']]")).containsExactly(removal(5, 7, true));
    Assertions.assertThat(analyze("a ''\nb")).containsExactly(removal(2, 4, true));
  }

  @DisplayName("should not remove automatically ambiguous or meaningful quotes")
  @Test
  void keepRemovalManual() {
    // WHEN THEN
    Assertions.assertThat(analyze("''b'' a ''")).containsExactly(removal(8, 10, false));
    Assertions.assertThat(analyze("a 12''")).containsExactly(removal(4, 6, false));
    Assertions.assertThat(analyze("[[a|'']]")).containsExactly(removal(4, 6, false));
    Assertions.assertThat(analyze("<ref>''</ref>")).containsExactly(removal(5, 7, false));
    Assertions.assertThat(analyze("{{x|a''}}")).containsExactly(removal(5, 7, false));
    Assertions.assertThat(analyze("a 'b ''")).containsExactly(removal(5, 7, false));
    Assertions.assertThat(analyze("a b' ''")).containsExactly(removal(5, 7, false));
  }

  @DisplayName("should close automatically quotes in areas with clear limits")
  @Test
  void closeInBoundedAreas() {
    // WHEN THEN
    Assertions.assertThat(analyze("<gallery>\nFile:a.jpg|''b\n</gallery>"))
        .containsExactly(closing(21, 24, "''b''", true));
    Assertions.assertThat(analyze("== ''a, b ==")).containsExactly(closing(3, 9, "''a, b''", true));
    Assertions.assertThat(analyze("== ''a l'b =="))
        .containsExactly(closing(3, 10, "''a l'b''", true));
    Assertions.assertThat(analyze("[[a|''b, c]] d"))
        .containsExactly(closing(4, 10, "''b, c''", true));
    Assertions.assertThat(analyze("[http://a.com ''b] c"))
        .containsExactly(closing(14, 17, "''b''", true));
    Assertions.assertThat(analyze("[[File:a.jpg|thumb|''b]]"))
        .containsExactly(closing(19, 22, "''b''", true));
    Assertions.assertThat(analyze("{|\n|+ ''a\n|}")).containsExactly(closing(6, 9, "''a''", true));
    Assertions.assertThat(analyze("{|\n| ''b || c\n|}"))
        .containsExactly(closing(5, 8, "''b''", true));
    Assertions.assertThat(analyze("{{x|a=''b}} c")).containsExactly(closing(6, 9, "''b''", true));
    Assertions.assertThat(analyze("== {{y}} ''abc __NOTOC__ =="))
        .containsExactly(closing(9, 14, "''abc''", true));
  }

  @DisplayName("should close automatically quotes before clean text in list items and tags")
  @Test
  void closeCleanTextInListsAndTags() {
    // WHEN THEN
    Assertions.assertThat(analyze("* ''abc d'ef.<ref>x</ref>"))
        .containsExactly(closing(2, 13, "''abc d'ef.''", true));
    Assertions.assertThat(analyze("<ref>''b c</ref> d"))
        .containsExactly(closing(5, 10, "''b c''", true));
    Assertions.assertThat(analyze("<small>''a</small> b"))
        .containsExactly(closing(7, 10, "''a''", true));
    Assertions.assertThat(analyze("* ''b 12")).containsExactly(closing(2, 8, "''b 12''", false));
    Assertions.assertThat(analyze("* ''b (c)")).containsExactly(closing(2, 9, "''b (c)''", false));
    Assertions.assertThat(analyze("* ''b, c")).containsExactly(closing(2, 8, "''b, c''", false));
  }

  @DisplayName("should not close automatically quotes in free text or ambiguous areas")
  @Test
  void keepClosingManual() {
    // WHEN THEN
    Assertions.assertThat(analyze("== ''a '''b''' c =="))
        .containsExactly(closing(3, 16, "''a '''b''' c''", false));
    Assertions.assertThat(analyze("''abc")).containsExactly(closing(0, 5, "''abc''", false));
    Assertions.assertThat(analyze("{{x|''b}}")).containsExactly(closing(4, 7, "''b''", false));
    Assertions.assertThat(analyze("== ''a \"b =="))
        .containsExactly(closing(3, 9, "''a \"b''", false));
    Assertions.assertThat(analyze("== ''a b' c =="))
        .containsExactly(closing(3, 11, "''a b' c''", false));
    Assertions.assertThat(analyze("== ''a 'b c =="))
        .containsExactly(closing(3, 11, "''a 'b c''", false));
  }

  @DisplayName("should close quotes after the following link or template")
  @Test
  void closeAfterElement() {
    // WHEN THEN
    Assertions.assertThat(analyze("''[[X]]")).containsExactly(closing(0, 7, "''[[X]]''", true));
    Assertions.assertThat(analyze("a ''[[X]].")).containsExactly(closing(2, 9, "''[[X]]''", true));
    Assertions.assertThat(analyze("a (''[[X]]) b"))
        .containsExactly(closing(3, 10, "''[[X]]''", true));
    Assertions.assertThat(analyze("a ''[[X]] b"))
        .containsExactly(closing(2, 9, "''[[X]]''", false));
    Assertions.assertThat(analyze("a ''{{X}}")).containsExactly(closing(2, 9, "''{{X}}''", false));
    Assertions.assertThat(analyze("a ''[http://a.com]"))
        .containsExactly(closing(2, 18, "''[http://a.com]''", true));
    Assertions.assertThat(analyze("{{x|''[[X]]}}"))
        .containsExactly(closing(4, 11, "''[[X]]''", false));
    Assertions.assertThat(analyze("a 'b ''[[X]]"))
        .containsExactly(closing(5, 12, "''[[X]]''", false));
  }

  @DisplayName("should close bold and italic opened together")
  @Test
  void closeBoldAndItalic() {
    // WHEN
    final List<CheckError> errors = analyze("== '''''a b ==");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                3,
                11,
                List.of(new Replacement("'''''a b'''''", "'''''...'''''", true))));
  }

  @DisplayName("should only report quotes that can't be fixed simply")
  @Test
  void reportWithoutSuggestion() {
    // WHEN THEN
    Assertions.assertThat(analyze("a ''{{X|''b''}}")).containsExactly(report(2, 4));
    Assertions.assertThat(analyze("a ''{{X\n|b}}")).containsExactly(report(2, 4));
    Assertions.assertThat(analyze("== a ''b ==")).containsExactly(report(5, 7));
    Assertions.assertThat(analyze("== ''a' ==")).containsExactly(report(3, 5));
  }

  @DisplayName("should fix only the automatic replacements with the global fix")
  @Test
  void globalFix() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis("Title", "== a'' ==\n''b\n* ''c");
    final GlobalFix globalFix = algorithm.globalFixes().getFirst();

    // WHEN
    final String fixedText = globalFix.fixedText().apply(analysis);

    // THEN
    Assertions.assertThat(fixedText).isEqualTo("== a ==\n''b\n* ''c''");
  }

  private static CheckError removal(final int begin, final int end, final boolean automatic) {
    return new CheckError(ALGORITHM, begin, end, List.of(new Replacement("", automatic)));
  }

  private static CheckError closing(
      final int begin, final int end, final String replacement, final boolean automatic) {
    return new CheckError(
        ALGORITHM, begin, end, List.of(new Replacement(replacement, "''...''", automatic)));
  }

  private static CheckError report(final int begin, final int end) {
    return new CheckError(ALGORITHM, begin, end, List.of());
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Title", text));
  }
}
