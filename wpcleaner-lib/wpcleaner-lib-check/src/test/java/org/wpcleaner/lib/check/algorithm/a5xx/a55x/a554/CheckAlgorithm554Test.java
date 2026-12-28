package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a554;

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
class CheckAlgorithm554Test {

  private static final int ALGORITHM = 554;
  private static final String GALLERY_START = "Text\n<gallery>\n";
  private static final String GALLERY_END = "\n</gallery>\nText";

  @Autowired private CheckAlgorithm554 algorithm;

  @DisplayName("should report a nowiki tag in a gallery, without suggestion")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<nowiki/>",
        "<nowiki />",
        "<NOWIKI/>",
        "<nowiki></nowiki>",
        "<nowiki>a</nowiki>",
        "<nowiki>[[a]]</nowiki>"
      })
  void detectNowiki(final String nowiki) {
    // GIVEN
    final String line = "File:A.jpg|Caption ";
    final String text = GALLERY_START + line + nowiki + GALLERY_END;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = GALLERY_START.length() + line.length();
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, begin, begin + nowiki.length(), List.of()));
  }

  @DisplayName("should report every nowiki tag of every gallery")
  @Test
  void detectSeveralNowiki() {
    // GIVEN
    final String text =
        "<gallery>\nFile:A.jpg|<nowiki>a</nowiki> <nowiki/>\n</gallery>\n"
            + "<gallery mode=packed>\n<nowiki/>File:B.jpg\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("<nowiki>a</nowiki>", "<nowiki/>", "<nowiki/>");
  }

  @DisplayName("should not report other nowiki tags")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<nowiki/> <nowiki>a</nowiki>\n<gallery>\nFile:A.jpg|b\n</gallery>\n<nowiki/>",
        "<gallery>\nFile:A.jpg|b\n</gallery> <nowiki/> <gallery>\nFile:B.jpg\n</gallery>",
        "<gallery>\nFile:A.jpg|<!-- <nowiki/> -->\n</gallery>",
        "<pre><gallery>\nFile:A.jpg|<nowiki/>\n</gallery></pre>",
        "<!-- <gallery>\nFile:A.jpg|<nowiki/>\n</gallery> -->",
        "<gallery>\nFile:A.jpg|<nowiki/>",
        "<gallery>\nFile:A.jpg|<nowiki>a\n</gallery>",
        "<gallery>\nFile:A.jpg|a</nowiki>\n</gallery>"
      })
  void ignoreOtherNowiki(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should automatically remove a blank nowiki pair starting a parameter")
  @ParameterizedTest
  @ValueSource(strings = {"<nowiki></nowiki>", "<nowiki> </nowiki>"})
  void removeBlankPair(final String nowiki) {
    // GIVEN
    final String line = "File:A.jpg|";
    final String text = GALLERY_START + line + nowiki + GALLERY_END;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = GALLERY_START.length() + line.length();
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, begin, begin + nowiki.length(), List.of(new Replacement("", true))));
  }

  @DisplayName("should not suggest removing other nowiki tags")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "File:A.jpg|<nowiki/>",
        "File:A.jpg|<nowiki>a</nowiki>",
        "File:A.jpg| <nowiki></nowiki>",
        "File:A.jpg|a<nowiki></nowiki>"
      })
  void keepOtherNowiki(final String line) {
    // WHEN
    final List<CheckError> errors = analyze(GALLERY_START + line + GALLERY_END);

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(error -> Assertions.assertThat(error.replacements()).isEmpty());
  }

  @DisplayName("should not remove a nowiki tag automatically outside the main namespace")
  @Test
  void manualOutsideMainNamespace() {
    // GIVEN
    final String text = GALLERY_START + "File:A.jpg|<nowiki></nowiki>" + GALLERY_END;

    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", text));

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .containsExactly(new Replacement("", false)));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }
}
