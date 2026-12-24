package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a537;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm537Test {

  private static final int ALGORITHM = 537;

  @Autowired private CheckAlgorithm537 algorithm;

  @DisplayName("should remove automatically unclosed quotes at the end of a title")
  @Test
  void removeQuotesAtEndOfTitle() {
    // WHEN
    final List<CheckError> errors =
        analyze("== Title'' ==\n=== Other ''' ===  \nText\n== x''''' ==");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 8, 10, List.of(new Replacement("", true))),
            new CheckError(ALGORITHM, 24, 27, List.of(new Replacement("", true))),
            new CheckError(ALGORITHM, 43, 48, List.of(new Replacement("", true))));
  }

  @DisplayName("should suggest closing or removing unclosed quotes before the end of a title")
  @Test
  void closeOrRemoveQuotes() {
    // WHEN
    final List<CheckError> errors = analyze("== A ''Title ==");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                5,
                12,
                List.of(new Replacement("''Title''", false), new Replacement("Title", false))));
  }

  @DisplayName("should close unclosed bold and italic")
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
                List.of(new Replacement("'''''a b'''''", false), new Replacement("a b", false))));
  }

  @DisplayName("should not suggest closing quotes after an apostrophe")
  @Test
  void ignoreClosingAfterApostrophe() {
    // WHEN
    final List<CheckError> errors = analyze("== ''a ' ==");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 3, 8, List.of(new Replacement("a '", false))));
  }

  @DisplayName("should not remove automatically quotes after another quote or apostrophe")
  @Test
  void keepRemovalManualAfterQuotes() {
    // WHEN
    final List<CheckError> errors =
        analyze("== L'été'' ==\n== \"A'' ==\n== ''a'' b'' ==\n== Title'''' ==");

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(
            new Replacement("", false),
            new Replacement("", false),
            new Replacement("", false),
            new Replacement("", false));
  }

  @DisplayName("should not suggest emptying a title")
  @Test
  void ignoreTitleWithOnlyQuotes() {
    // WHEN
    final List<CheckError> errors = analyze("== '' ==");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 3, 5, List.of()));
  }

  @DisplayName("should not suggest replacements for quotes unclosed in a template or a reference")
  @Test
  void reportWithoutReplacementInsideContainer() {
    // WHEN
    final List<CheckError> errors =
        analyze("== {{a|''b}} c ==\n== d<ref>''e</ref> ==\n== {{a|''b}} ''c ==");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(List.of(), List.of(), List.of());
  }

  @DisplayName("should not report balanced or literal quotes")
  @Test
  void ignoreBalancedQuotes() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "== ''a'' '''b''' '''''c''''' ==\n== l'''Étranger'' ==\n== d'un e ==\n"
                + "== <nowiki>''</nowiki> <!-- '' --> ==\n== [[f|''g]]'' ==");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report unclosed quotes outside titles")
  @Test
  void ignoreQuotesOutsideTitles() {
    // WHEN
    final List<CheckError> errors =
        analyze("''a\n== b ==\n'''c\n<!--\n== ''d ==\n--><nowiki>\n== ''e ==\n</nowiki>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Title", text));
  }
}
