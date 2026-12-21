package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a533;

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
class CheckAlgorithm533Test {

  private static final int ALGORITHM = 533;

  @Autowired private CheckAlgorithm533 algorithm;

  @DisplayName("should report a link with two colons and replace it automatically with one colon")
  @Test
  void reportDoubleColon() {
    // WHEN
    final List<CheckError> errors = analyze("A [[::Test]] b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 12, List.of(new Replacement("[[:Test]]", true))));
  }

  @DisplayName("should keep the text and the anchor of the link")
  @Test
  void keepTextAndAnchor() {
    // WHEN
    final List<CheckError> errors = analyze("[[::Test#Part|text]]");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, 20, List.of(new Replacement("[[:Test#Part|text]]", true))));
  }

  @DisplayName("should remove all the extra colons and the spaces before them")
  @Test
  void removeAllExtraColons() {
    // WHEN
    final List<CheckError> errors = analyze("[[:::Test]] [[ ::Test]]");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 11, List.of(new Replacement("[[:Test]]", true))),
            new CheckError(ALGORITHM, 12, 23, List.of(new Replacement("[[:Test]]", true))));
  }

  @DisplayName("should report links to a namespace")
  @Test
  void reportLinkToNamespace() {
    // WHEN
    final List<CheckError> errors = analyze("[[::File:A.png|B]]");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 18, List.of(new Replacement("[[:File:A.png|B]]", true))));
  }

  @DisplayName("should not report links with no colon or one colon")
  @Test
  void ignoreOtherLinks() {
    // WHEN
    final List<CheckError> errors =
        analyze("[[Test]] [[:Test]] [[:File:A.png]] [[Test|::a]] [[Test:: a]]");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report links in comments or nowiki")
  @Test
  void ignoreNonWikiAreas() {
    // WHEN
    final List<CheckError> errors = analyze("<!-- [[::A]] --> <nowiki>[[::B]]</nowiki> [[::C]]");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(42);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Title", text));
  }
}
