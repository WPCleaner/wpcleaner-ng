package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a035;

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
class CheckAlgorithm035Test {

  private static final int ALGORITHM = 35;

  @Autowired private CheckAlgorithm035 algorithm;

  @DisplayName("should report gallery images without description")
  @Test
  void reportImagesWithoutDescription() {
    // GIVEN
    final String text =
        "<gallery>\nFile:A.jpg\nImage:B.png|Description\nC.svg\n  \nFile:D.jpg|thumb\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("C.svg");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 10, 20, List.of()),
            new CheckError(ALGORITHM, second, second + 5, List.of()));
  }

  @DisplayName("should report gallery images with only a blank caption or options")
  @Test
  void reportImagesWithoutCaption() {
    // GIVEN
    final String text =
        "<gallery>\nFile:A.jpg|\nFile:B.jpg| \nFile:C.jpg|alt=Text|link=Page\n"
            + "File:D.jpg|alt=Text|Caption\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("File:B.jpg");
    final int third = text.indexOf("File:C.jpg");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 10, 21, List.of()),
            new CheckError(ALGORITHM, second, second + 12, List.of()),
            new CheckError(ALGORITHM, third, third + 29, List.of()));
  }

  @DisplayName("should report images in each gallery, whatever its attributes")
  @Test
  void reportImagesInEachGallery() {
    // GIVEN
    final String text =
        "<gallery caption=\"Images\">\nFile:A.jpg\n</gallery>\n<GALLERY>File:B.jpg</GALLERY>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("File:B.jpg");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 27, 37, List.of()),
            new CheckError(ALGORITHM, second, second + 10, List.of()));
  }

  @DisplayName("should ignore lines that are not files with an extension")
  @Test
  void ignoreLinesNotFiles() {
    // GIVEN
    final String text =
        "<gallery>\nFile:NoExtension\nCategory:A.jpg\n.jpg\n<!-- File:A.jpg -->\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore images outside a complete gallery")
  @Test
  void ignoreImagesOutsideGallery() {
    // GIVEN
    final String text =
        "File:A.jpg\n<nowiki><gallery>\nFile:B.jpg\n</gallery></nowiki>\n<gallery>\nFile:C.jpg";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Page", text));
  }
}
