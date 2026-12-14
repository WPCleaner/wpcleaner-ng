package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a507;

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
class CheckAlgorithm507Test {

  private static final int ALGORITHM = 507;

  @Autowired private CheckAlgorithm507 algorithm;

  @DisplayName("should report each gallery without caption on its opening tag")
  @Test
  void reportGalleriesWithoutCaption() {
    // GIVEN
    final String text =
        "<gallery>\nFile:A.jpg|A\n</gallery>\n<gallery mode=\"packed\" >\nFile:B.jpg\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("<gallery mode");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 9, List.of()),
            new CheckError(ALGORITHM, second, second + 24, List.of()));
  }

  @DisplayName("should report galleries with a blank caption or without any image")
  @Test
  void reportBlankCaptions() {
    // GIVEN
    final String text =
        "<gallery caption=\"\">\n</gallery><gallery caption=\"  \">File:A.jpg</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("<gallery caption=\"  ");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 20, List.of()),
            new CheckError(ALGORITHM, second, second + 22, List.of()));
  }

  @DisplayName("should ignore galleries with a caption, whatever its case")
  @Test
  void ignoreGalleriesWithCaption() {
    // GIVEN
    final String text =
        "<gallery caption=\"Images\">\nFile:A.jpg\n</gallery>\n"
            + "<GALLERY CAPTION='Others'>File:B.jpg</GALLERY>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore galleries that are not complete or are not analyzed")
  @Test
  void ignoreIncompleteGalleries() {
    // GIVEN
    final String text =
        "<gallery/>\n<nowiki><gallery>\nFile:B.jpg\n</gallery></nowiki>\n<gallery>\nFile:C.jpg";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Page", text));
  }
}
