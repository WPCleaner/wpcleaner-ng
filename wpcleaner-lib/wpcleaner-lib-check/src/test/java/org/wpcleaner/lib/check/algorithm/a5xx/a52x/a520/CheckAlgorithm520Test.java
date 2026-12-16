package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a520;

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
class CheckAlgorithm520Test {

  private static final int ALGORITHM = 520;
  private static final String ARTICLE = "Paris";

  @Autowired private CheckAlgorithm520 algorithm;

  @DisplayName("should report each snowman and pawn, suggesting to remove it")
  @Test
  void reportWeirdCharacters() {
    // GIVEN
    final String text = "a☃b ♙ c☃";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    final List<Replacement> removal = List.of(new Replacement("", false));
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 1, 2, removal),
            new CheckError(ALGORITHM, 4, 5, removal),
            new CheckError(ALGORITHM, 7, 8, removal));
  }

  @DisplayName("should report weird characters inside templates, links and comments")
  @Test
  void reportInsideEveryArea() {
    // GIVEN
    final String text = "{{a|☃}} [[b|☃]] <!-- ☃ --> <nowiki>☃</nowiki>";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors).hasSize(4);
  }

  @DisplayName("should not report a text without weird characters")
  @Test
  void ignoreCleanText() {
    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, "Some text, ♟ ☀ and é.");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report pages outside the main namespace")
  @Test
  void ignoreOtherNamespaces() {
    // WHEN
    final List<CheckError> errors = analyze("Utilisateur:Test", "a☃b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
