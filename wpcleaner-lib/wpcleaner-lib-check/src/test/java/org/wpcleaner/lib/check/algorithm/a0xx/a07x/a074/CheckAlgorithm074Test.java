package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a074;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm074Test {

  private static final int ALGORITHM = 74;

  @Autowired private CheckAlgorithm074 algorithm;

  @DisplayName("should report a link without target and suggest a link to its text or its text")
  @Test
  void linkWithoutTarget() {
    // GIVEN
    final String link = "[[|Paris]]";
    final String text = "Texte " + link + " fin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(link);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + link.length(),
                List.of(new Replacement("[[Paris]]", false), new Replacement("Paris", false))));
  }

  @DisplayName("should report a link with a blank target or a leading colon and no target")
  @ParameterizedTest
  @ValueSource(strings = {"[[ |Paris]]", "[[:|Paris]]", "[[ : |Paris]]"})
  void blankTarget(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                text.length(),
                List.of(new Replacement("[[Paris]]", false), new Replacement("Paris", false))));
  }

  @DisplayName("should report a link without target and text with no suggestion")
  @ParameterizedTest
  @ValueSource(strings = {"[[]]", "[[ ]]", "[[|]]", "[[ | ]]"})
  void withoutText(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 0, text.length(), List.of()));
  }

  @DisplayName("should not report links with a target or an anchor")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Paris]]",
        "[[Paris|Ville]]",
        "[[#Histoire]]",
        "[[#Histoire|Histoire]]",
        "<nowiki>[[|Paris]]</nowiki>",
        "<!-- [[|Paris]] -->"
      })
  void notReported(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(text));
  }
}
