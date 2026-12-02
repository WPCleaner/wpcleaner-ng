package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a049;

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
class CheckAlgorithm049Test {

  private static final int ALGORITHM = 49;

  @Autowired private CheckAlgorithm049 algorithm;

  @DisplayName(
      "should suggest a wiki heading of the same level for a heading tag alone on its line")
  @Test
  void replaceHeadingTag() {
    // GIVEN
    final String text = "<h2>Title</h2>\na\n<H3 id=\"x\"> Other title </h3 >\nb\n<h6>Last</h6>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<h2>Title</h2>", List.of(new Replacement("== Title ==", false))),
            error(
                text,
                "<H3 id=\"x\"> Other title </h3 >",
                List.of(new Replacement("=== Other title ===", false))),
            error(text, "<h6>Last</h6>", List.of(new Replacement("====== Last ======", false))));
  }

  @DisplayName(
      "should not suggest a replacement for a heading tag inside a line or on several lines")
  @Test
  void reportWithoutReplacement() {
    // GIVEN
    final String text = "a <h2>Title</h2>\n<h2>Title</h2> b\n<h2>Long\ntitle</h2>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<h2>Title</h2>", List.of()),
            error(text, "<h2>Title</h2> b", "<h2>Title</h2>", List.of()),
            error(text, "<h2>Long\ntitle</h2>", List.of()));
  }

  @DisplayName("should report heading tags above level 6 without replacement")
  @Test
  void reportHighLevelWithoutReplacement() {
    // GIVEN
    final String text = "<h7>Title</h7>\n<h9>Other</h9>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<h7>Title</h7>", List.of()), error(text, "<h9>Other</h9>", List.of()));
  }

  @DisplayName("should not report unclosed, unopened or self closed heading tags")
  @Test
  void ignoreIncompleteTags() {
    // GIVEN
    final String text = "<h2>Title\na</h3>\n<h4 />";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report heading tags in subject namespaces, but not in talk pages")
  @Test
  void ignoreNamespaces() {
    // GIVEN
    final String text = "<h2>Title</h2>";

    // WHEN
    final List<CheckError> userErrors = analyze("Utilisateur:Paris", text);
    final List<CheckError> talkErrors = analyze("Discussion utilisateur:Paris", text);

    // THEN
    Assertions.assertThat(userErrors).hasSize(1);
    Assertions.assertThat(talkErrors).isEmpty();
  }

  @DisplayName("should not report other tags, or heading tags in comments and non wiki content")
  @Test
  void ignoreOtherTags() {
    // GIVEN
    final String text =
        "<b>a</b> <hr> <!-- <h2>a</h2> --> <nowiki><h2>a</h2></nowiki> <pre><h2>a</h2></pre> <syntaxhighlight lang=\"x\"><h2>a</h2></syntaxhighlight> <source lang=\"x\"><h2>a</h2></source>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError error(
      final String text, final String found, final List<Replacement> replacements) {
    return error(text, found, found, replacements);
  }

  private static CheckError error(
      final String text,
      final String context,
      final String found,
      final List<Replacement> replacements) {
    final int begin = text.indexOf(context) + context.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), replacements);
  }
}
