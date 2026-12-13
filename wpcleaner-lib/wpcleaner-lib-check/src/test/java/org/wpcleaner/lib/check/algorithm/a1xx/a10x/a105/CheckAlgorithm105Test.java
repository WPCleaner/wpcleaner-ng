package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a105;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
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
class CheckAlgorithm105Test {

  private static final int ALGORITHM = 105;

  @Autowired private CheckAlgorithm105 algorithm;

  @DisplayName("should report a line ending with equal signs but not starting with them")
  @Test
  void reportHeadingWithoutOpeningEquals() {
    // GIVEN
    final String text = "Text\nHistory == \nMore text\n Early years===\t\nEnd";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "History ==", "== History =="),
            error(text, " Early years===", "=== Early years ==="));
  }

  @DisplayName("should report a heading with fewer opening than closing equal signs")
  @Test
  void reportHeadingWithShorterOpening() {
    // GIVEN
    final String text = "= History ==\n==Early years ====";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "= History ==", "= History =", "== History =="),
            error(text, "==Early years ====", "== Early years ==", "==== Early years ===="));
  }

  @DisplayName("should report the last line of the text")
  @Test
  void reportLastLine() {
    // GIVEN
    final String text = "Text\nHistory ==";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "History ==", "== History =="));
  }

  @DisplayName("should ignore correct headings and lines without two closing equal signs")
  @Test
  void ignoreCorrectLines() {
    // GIVEN
    final String text =
        "== History ==\n=== Early years ==\n====\n==\nText =\na == b\n=a=\nText\n\n=";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore table cells")
  @Test
  void ignoreTableCells() {
    // GIVEN
    final String text = "| a ==\n{|\n| b ==\n|}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore equal signs in comments, non wiki tags, code and timelines")
  @Test
  void ignoreAreas() {
    // GIVEN
    final String text =
        "<!-- a ==\n-->\n<nowiki>b ==\n</nowiki>\n<code>c ==\n</code>\n<pre>\nd ==\n</pre>\n"
            + "{{#tag:timeline|\ne ==\n}}\n{{#tag: Timeline |\nf ==\n}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore headings preceded by comments on their line")
  @Test
  void ignoreHeadingsPrecededByComments() {
    // GIVEN
    final String text = "<!-- a --><!-- b -->== History ==\n<!-- c\nd -->=== Early years ===";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report a heading without opening equal signs after a comment")
  @Test
  void reportHeadingWithoutOpeningEqualsAfterComment() {
    // GIVEN
    final String text = "<!-- a -->History ==";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "History ==", "== History =="));
  }

  @DisplayName("should report headings followed by comments on their line")
  @Test
  void reportHeadingsFollowedByComments() {
    // GIVEN
    final String text =
        "== History === <!-- a -->\nEarly years ==<!-- b --> <!-- c\nd -->\n== Notes == <!-- e -->";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "== History ===", "== History ==", "=== History ==="),
            error(text, "Early years ==", "== Early years =="));
  }

  @DisplayName("should report equal signs in other functions")
  @Test
  void reportInOtherFunctions() {
    // GIVEN
    final String text = "{{#tag:ref|\nHistory ==\n}}\n{{#if:timeline|\nEarly years ==\n}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "History ==", "== History =="),
            error(text, "Early years ==", "== Early years =="));
  }

  @DisplayName("should ignore equal signs ending an external link")
  @Test
  void ignoreExternalLinks() {
    // GIVEN
    final String text = "http://example.org/a?b==\n[http://example.org/c d ==]\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report equal signs after an external link with brackets")
  @Test
  void reportAfterExternalLinkWithBrackets() {
    // GIVEN
    final String text = "[http://example.org/c d] ==";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, text, "== [http://example.org/c d] =="));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private static CheckError error(
      final String text, final String error, final String... replacements) {
    final int begin = text.indexOf(error);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + error.length(),
        Arrays.stream(replacements)
            .map(replacement -> new Replacement(replacement, false))
            .toList());
  }
}
