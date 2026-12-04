package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a066;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm066Test {

  private static final int ALGORITHM = 66;
  private static final String TITLE = "Lyon";
  private static final String LABEL = "Remove <small> tags";

  @Autowired private CheckAlgorithm066 algorithm;

  @DisplayName("should report a caption fully in small")
  @Test
  void reportFullSmallCaption() {
    // GIVEN
    final String caption = "<small>Vue de [[Lyon]]</small>";
    final String text = "a [[Fichier:Lyon.jpg|thumb| " + caption + " ]] b";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, caption, "Vue de [[Lyon]]"));
  }

  @DisplayName("should report a caption followed by image options")
  @Test
  void reportCaptionBeforeOptions() {
    // GIVEN
    final String caption = "<SMALL>Vue de Lyon</SMALL>";
    final String text = "[[File:Lyon.jpg|" + caption + "|thumb]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, caption, "Vue de Lyon"));
  }

  @DisplayName("should report consecutive and nested small tags, removing all of them")
  @Test
  void reportConsecutiveAndNestedTags() {
    // GIVEN
    final String caption = "<small>Vue <small>de</small></small><small> Lyon</small>";
    final String text = "[[File:Lyon.jpg|thumb|" + caption + "]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, caption, "Vue de Lyon"));
  }

  @DisplayName("should report a small tag left open until the end of the caption")
  @Test
  void reportUnclosedTag() {
    // GIVEN
    final String caption = "<small>Vue de Lyon";
    final String text = "[[File:Lyon.jpg|thumb|" + caption + "]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, caption, "Vue de Lyon"));
  }

  @DisplayName("should report each image with a caption fully in small")
  @Test
  void reportEachImage() {
    // GIVEN
    final String text =
        "[[File:A.jpg|<small>a</small>]] [[File:B.jpg|b]] [[File:C.jpg|<small>c</small>]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int last = text.lastIndexOf("<small>c");
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<small>a</small>", "a"),
            new CheckError(
                ALGORITHM,
                last,
                last + "<small>c</small>".length(),
                List.of(new Replacement("c", LABEL, false))));
  }

  @DisplayName("should not report text outside small tags")
  @Test
  void ignorePartialSmall() {
    // GIVEN
    final String text =
        "[[File:A.jpg|Vue <small>de Lyon</small>]] [[File:B.jpg|<small>Vue de</small> Lyon]]"
            + " [[File:C.jpg|<small>Vue</small> <small>Lyon</small>]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a caption with only a self-closing small tag")
  @Test
  void ignoreSelfClosingOnly() {
    // GIVEN
    final String text = "[[File:Lyon.jpg|thumb|<small/>]]";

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
        "[[File:Lyon.jpg|<small>Vue</small>|de Lyon]] [[File:Lyon.jpg|alt=<small>a</small>]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report small tags outside images")
  @Test
  void ignoreOutsideImages() {
    // GIVEN
    final String text = "[[Lyon|<small>ville</small>]] <small>[[File:Lyon.jpg]]</small>";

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
        "[[File:A.jpg|<!--<small>-->a]] [[File:B.jpg|<nowiki><small></nowiki>b]]"
            + " <!-- [[File:C.jpg|<small>c</small>]] -->";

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
