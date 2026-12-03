package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a058;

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
class CheckAlgorithm058Test {

  private static final int ALGORITHM = 58;

  @Autowired private CheckAlgorithm058 algorithm;

  @DisplayName(
      "should not report headings with a lower case letter or less than 10 upper case letters")
  @Test
  void ignoreHeadingsNotInCapitals() {
    Assertions.assertThat(
            analyze("== ABCDEFGHIJKLMNOp ==\n== aBCDEFGHIJKLMNO ==\n== ABCDE 12345 FGHI ==\n== =="))
        .isEmpty();
  }

  @DisplayName("should report a heading in capitals with the rest of the heading in lower case")
  @Test
  void reportHeadingInCapitals() {
    Assertions.assertThat(analyze("a\n=== ABCDE FGHÉJ ===\nb"))
        .containsExactly(
            new CheckError(
                ALGORITHM, 2, 21, List.of(new Replacement("=== Abcde fghéj ===", false))));
  }

  @DisplayName("should report a heading with exactly 10 upper case letters and other characters")
  @Test
  void reportHeadingWithTenCapitals() {
    Assertions.assertThat(analyze("== 1 ABCDE-FGHIJ 2 == <!-- c -->"))
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, 21, List.of(new Replacement("== 1 abcde-fghij 2 ==", false))));
  }

  @DisplayName("should report headings in capitals in even namespaces only")
  @Test
  void checkNamespaces() {
    Assertions.assertThat(analyze("Modèle:Paris", "== ABCDEFGHIJ ==")).hasSize(1);
    Assertions.assertThat(analyze("Discussion utilisateur:Paris", "== ABCDEFGHIJ ==")).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return analyze("Paris", text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
