package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a077;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm077Test {

  private static final int ALGORITHM = 77;
  private static final String TITLE = "Lyon";
  private static final String LABEL = "Remove <small> tags";

  @Autowired private CheckAlgorithm077 algorithm;

  @DisplayName("should report a caption partially in small")
  @Test
  void reportPartialSmallCaption() {
    // GIVEN
    final String caption = "Vue de [[Lyon]] <small>(1900)</small>";
    final String text = "a [[Fichier:Lyon.jpg|thumb| " + caption + " ]] b";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, caption, "Vue de [[Lyon]] (1900)"));
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "<small>Vue de</small> Lyon;Vue de Lyon",
        "<small>Vue</small> <small>Lyon</small>;Vue Lyon",
        "Vue <SMALL>de <small>Lyon</small></SMALL> en 1900;Vue de Lyon en 1900",
        "Vue de <small>Lyon;Vue de Lyon",
        "Vue<small/> de <small>Lyon</small>;Vue de Lyon"
      })
  @DisplayName("should report text outside small tags and remove all the small tags")
  @ParameterizedTest
  void reportTextOutsideSmallTags(final String caption, final String fixed) {
    // GIVEN
    final String text = "[[File:Lyon.jpg|thumb|" + caption + "]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, caption, fixed));
  }

  @DisplayName("should report a caption followed by image options")
  @Test
  void reportCaptionBeforeOptions() {
    // GIVEN
    final String caption = "Vue <small>de Lyon</small>";
    final String text = "[[File:Lyon.jpg|" + caption + "|thumb]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, caption, "Vue de Lyon"));
  }

  @DisplayName("should report each image with a caption partially in small")
  @Test
  void reportEachImage() {
    // GIVEN
    final String text =
        "[[File:A.jpg|a <small>b</small>]] [[File:B.jpg|b]] [[File:C.jpg|c <small>d</small>]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int last = text.lastIndexOf("c <small>d");
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "a <small>b</small>", "a b"),
            new CheckError(
                ALGORITHM,
                last,
                last + "c <small>d</small>".length(),
                List.of(new Replacement("c d", LABEL, false))));
  }

  @DisplayName("should not report a caption fully in small")
  @Test
  void ignoreFullSmall() {
    // GIVEN
    final String text =
        "[[File:A.jpg| <small>Vue de Lyon</small> ]] [[File:B.jpg|<small>Vue <small>de</small></small><small> Lyon</small>]]"
            + " [[File:C.jpg|<small>Vue de Lyon]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a caption with only a self-closing small tag")
  @Test
  void ignoreSelfClosingOnly() {
    // GIVEN
    final String text = "[[File:Lyon.jpg|thumb|Vue <small/> de Lyon]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report small tags in a parameter other than the caption")
  @Test
  void ignoreOtherParameters() {
    // GIVEN
    final String text =
        "[[File:Lyon.jpg|a <small>Vue</small>|de Lyon]] [[File:Lyon.jpg|alt=a <small>b</small>]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report small tags outside images")
  @Test
  void ignoreOutsideImages() {
    // GIVEN
    final String text = "[[Lyon|la <small>ville</small>]] a <small>[[File:Lyon.jpg|b]]</small>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report small tags inside comments or nowiki")
  @Test
  void ignoreCommentsAndNowiki() {
    // GIVEN
    final String text =
        "[[File:A.jpg|a<!--<small>-->a]] [[File:B.jpg|b<nowiki><small></nowiki>b]]"
            + " <!-- [[File:C.jpg|c <small>c</small>]] -->";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(TITLE, text);
    return algorithm.analyze(analysis);
  }

  private static CheckError error(final String text, final String caption, final String fixed) {
    final int begin = text.indexOf(caption);
    return new CheckError(
        ALGORITHM, begin, begin + caption.length(), List.of(new Replacement(fixed, LABEL, false)));
  }
}
