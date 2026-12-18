package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a522;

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
class CheckAlgorithm522Test {

  private static final int ALGORITHM = 522;

  @Autowired private CheckAlgorithm522 algorithm;

  @DisplayName("should report empty titles and suggest removing them with their line break")
  @Test
  void reportEmptyTitles() {
    // GIVEN
    final String text = "a\n==  ==\nb\n=== \t ===\nc\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "==  ==\n"), error(text, "=== \t ===\n"));
  }

  @DisplayName("should report an empty title at the end of the text")
  @Test
  void reportEmptyTitleAtEnd() {
    // GIVEN
    final String text = "a\n== ==";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "== =="));
  }

  @DisplayName("should report titles containing only comments and empty nowiki tags")
  @Test
  void reportTitlesWithInvisibleElements() {
    // GIVEN
    final String text =
        "a\n== <!-- b --> ==\nc\n== <nowiki /> ==\nd\n== <nowiki> </nowiki><!--e--> ==\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "== <!-- b --> ==\n"),
            error(text, "== <nowiki /> ==\n"),
            error(text, "== <nowiki> </nowiki><!--e--> ==\n"));
  }

  @DisplayName("should not report titles with visible text")
  @Test
  void ignoreTitlesWithText() {
    // GIVEN
    final String text =
        "== a ==\n== <!-- b --> c ==\n== <nowiki>d</nowiki> ==\n== {{e}} ==\n== = ==\n=== ==\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report empty titles in comments or nowiki")
  @Test
  void ignoreTitlesInIgnoredAreas() {
    // GIVEN
    final String text = "<!--\n== ==\n-->\n<nowiki>\n== ==\n</nowiki>\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private static CheckError error(final String text, final String title) {
    final int begin = text.indexOf(title);
    return new CheckError(
        ALGORITHM, begin, begin + title.length(), List.of(new Replacement("", false)));
  }
}
