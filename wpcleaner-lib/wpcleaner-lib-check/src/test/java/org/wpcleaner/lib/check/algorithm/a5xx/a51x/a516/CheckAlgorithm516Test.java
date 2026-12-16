package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a516;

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

@CheckSpringBootTest
class CheckAlgorithm516Test {

  private static final String MAIN_TITLE = "Page";
  private static final String BREAK = "<br />";

  @Autowired private CheckAlgorithm516 algorithm;

  @DisplayName("should report every break tag in the main namespace, without suggestion")
  @Test
  void reportBreakTags() {
    // GIVEN
    final String text = "Line 1" + BREAK + "Line 2<br>Line 3</br>Line 4<BR/>";

    // WHEN
    final List<CheckError> errors = analyze(MAIN_TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(
            Assertions.tuple(6, 12),
            Assertions.tuple(18, 22),
            Assertions.tuple(28, 33),
            Assertions.tuple(39, 44));
    Assertions.assertThat(errors)
        .allSatisfy(error -> Assertions.assertThat(error.suggestions()).isEmpty());
  }

  @DisplayName("should not report other tags")
  @Test
  void ignoreOtherTags() {
    Assertions.assertThat(analyze(MAIN_TITLE, "A<small>b</small><brx />c<hr />")).isEmpty();
  }

  @DisplayName("should not report a break inside a comment or a nowiki tag")
  @Test
  void ignoreIgnoredAreas() {
    Assertions.assertThat(analyze(MAIN_TITLE, "<!-- a<br /> --><nowiki>b<br /></nowiki>"))
        .isEmpty();
  }

  @DisplayName("should not report break tags outside the main namespace")
  @Test
  void ignoreOtherNamespaces() {
    Assertions.assertThat(analyze("Utilisateur:Page", "A" + BREAK + "B")).isEmpty();
    Assertions.assertThat(analyze("Modèle:Page", "A" + BREAK + "B")).isEmpty();
    Assertions.assertThat(analyze("Catégorie:Page", "A" + BREAK + "B")).isEmpty();
  }

  @DisplayName("should not report a page without break tag")
  @Test
  void ignorePageWithoutBreak() {
    Assertions.assertThat(analyze(MAIN_TITLE, "Nothing special")).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
