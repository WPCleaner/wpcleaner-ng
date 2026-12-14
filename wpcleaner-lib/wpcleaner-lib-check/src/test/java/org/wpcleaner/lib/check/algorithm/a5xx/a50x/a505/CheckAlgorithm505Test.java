package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a505;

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
class CheckAlgorithm505Test {

  private static final int ALGORITHM = 505;

  @Autowired private CheckAlgorithm505 algorithm;

  @DisplayName("should report images without alternative description")
  @Test
  void reportImagesWithoutAlternativeDescription() {
    // GIVEN
    final String text = "[[File:A.jpg]] text [[File:B.jpg|thumb|Caption]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("[[File:B.jpg");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 14, List.of()),
            new CheckError(ALGORITHM, second, text.length(), List.of()));
  }

  @DisplayName("should report images with an empty alternative description")
  @Test
  void reportImagesWithEmptyAlternativeDescription() {
    // GIVEN
    final String text = "[[File:A.jpg|alt=]] [[File:B.jpg|alt=  |thumb]] [[File:C.jpg|alt]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).hasSize(3);
  }

  @DisplayName("should not report images with an alternative description")
  @Test
  void ignoreImagesWithAlternativeDescription() {
    // GIVEN
    final String text = "[[File:A.jpg|alt=Text]] [[Image:B.jpg|thumb|alt=Text|Caption]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report links to files and categories")
  @Test
  void ignoreLinks() {
    // GIVEN
    final String text = "[[:File:A.jpg]] [[Page]] [[Category:Cat]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Page", text));
  }
}
