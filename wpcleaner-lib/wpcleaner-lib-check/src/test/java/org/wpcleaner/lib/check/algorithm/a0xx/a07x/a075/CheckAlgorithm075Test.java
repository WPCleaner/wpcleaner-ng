package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a075;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm075Test {

  private static final int ALGORITHM = 75;

  @Autowired private CheckAlgorithm075 algorithm;

  @CsvSource({
    "'* a', ':* b', '** b'",
    "'# a', ':# b', '## b'",
    "'# a', ':* b', '#* b'",
    "'*# a', '::* b', '*#* b'",
    "'*# a', ':* b', '** b'",
  })
  @DisplayName("should report an indented item after a list item and replace the indent")
  @ParameterizedTest
  void indentedItem(final String listItem, final String indentedItem, final String replacement) {
    // GIVEN
    final String text = "Texte\n" + listItem + "\n" + indentedItem + "\nFin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(indentedItem);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + indentedItem.length(),
                List.of(new Replacement(replacement, true))));
  }

  @DisplayName("should report consecutive indented items, with the prefix of the list item")
  @Test
  void consecutiveIndentedItems() {
    // GIVEN
    final String text = "* a\n:* b\n:# c\n::* d\n* e";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 4, 8, List.of(new Replacement("** b", true))),
            new CheckError(ALGORITHM, 9, 13, List.of(new Replacement("*# c", true))),
            new CheckError(ALGORITHM, 14, 19, List.of(new Replacement("*:* d", false))));
  }

  @DisplayName("should not fix automatically an indented item after an empty line")
  @Test
  void afterEmptyLine() {
    // GIVEN
    final String text = "* a\n\n:* b\n:* c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 5, 9, List.of(new Replacement("** b", false))),
            new CheckError(ALGORITHM, 10, 14, List.of(new Replacement("** c", false))));
  }

  @DisplayName("should not report indented items not following a bullet or numbered list item")
  @ParameterizedTest
  @ValueSource(
      strings = {
        ":* a",
        "Texte\n:* a",
        "; a\n:* b",
        ": a\n:* b",
        "* a\nTexte\n:* b",
        "* a\n:: b",
        "* a\n: b",
        "* a\n:",
        "* a\n** b",
        "* a\n:; b",
        "* a\n<!-- :* b -->",
      })
  void notReported(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should stop at the first item that is not an indented list item")
  @Test
  void stopAtOtherItem() {
    // GIVEN
    final String text = "* a\n: b\n:* c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @CsvSource({
    "Paris, 1",
    "Wikipédia:Paris, 1",
    "Utilisateur:Paris, 1",
    "Discussion utilisateur:Paris, 0"
  })
  @DisplayName("should report in articles and other non talk namespaces only")
  @ParameterizedTest
  void namespaces(final String title, final int expectedCount) {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, "* a\n:* b"));

    // THEN
    Assertions.assertThat(errors).hasSize(expectedCount);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(text));
  }
}
