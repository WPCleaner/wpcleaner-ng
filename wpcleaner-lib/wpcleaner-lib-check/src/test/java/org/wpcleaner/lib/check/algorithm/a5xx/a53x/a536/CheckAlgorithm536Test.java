package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a536;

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
class CheckAlgorithm536Test {

  private static final int ALGORITHM = 536;

  @Autowired private CheckAlgorithm536 algorithm;

  @DisplayName("should report a span ending with a space before a span and move the space after it")
  @Test
  void reportSpanFollowedBySpan() {
    // WHEN
    final List<CheckError> errors = analyze("A <span style=\"x\">b </span><span>c</span>");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 2, 27, List.of(new Replacement("<span style=\"x\">b</span> ", false))));
  }

  @DisplayName("should move all the trailing spaces")
  @Test
  void moveAllTrailingSpaces() {
    // WHEN
    final List<CheckError> errors = analyze("<span> b c   </span ><SPAN>d</SPAN>");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, 21, List.of(new Replacement("<span> b c</span >   ", false))));
  }

  @DisplayName("should report a span followed by a closing span or an a tag")
  @Test
  void reportSpanFollowedByClosingSpanOrLinkTag() {
    // WHEN
    final List<CheckError> errors =
        analyze("<span><span>b </span></span> <span>c </span><a href=\"x\">d</a>");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(6, 29);
  }

  @DisplayName("should not report a span without trailing space or with only spaces")
  @Test
  void ignoreSpanWithoutTrailingSpace() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "<span> b</span><span>  </span><span></span><span>c\n</span><span>d&nbsp;</span><span>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a span not directly followed by a span or a link tag")
  @Test
  void ignoreSpanNotFollowedBySpan() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "<span>a </span> <span>b </span>c<span>d </span><br><span>e </span><!-- f -->"
                + "<span>g </span>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report other tags or incomplete spans")
  @Test
  void ignoreOtherTags() {
    // WHEN
    final List<CheckError> errors =
        analyze("<small>a </small><span>b</span> c </span><span>d </span> <span /><span>e</span>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report spans in comments or nowiki")
  @Test
  void ignoreNonWikiAreas() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "<!-- <span>a </span><span> --><nowiki><span>b </span><span></nowiki>"
                + "<span>c </span><span>");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(68);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Title", text));
  }
}
