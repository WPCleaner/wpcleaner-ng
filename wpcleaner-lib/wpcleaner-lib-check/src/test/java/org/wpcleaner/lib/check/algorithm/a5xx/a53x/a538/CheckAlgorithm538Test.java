package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a538;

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
class CheckAlgorithm538Test {

  private static final int ALGORITHM = 538;
  private static final List<Replacement> REMOVAL = List.of(new Replacement("", true));

  @Autowired private CheckAlgorithm538 algorithm;

  @DisplayName("should report the spaces and tabs after a heading and remove them")
  @Test
  void reportWhitespaceAfterHeading() {
    // WHEN
    final List<CheckError> errors = analyze("== A == \t \nText\n=== B ===\t\n== C ==  ");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 7, 10, REMOVAL),
            new CheckError(ALGORITHM, 25, 26, REMOVAL),
            new CheckError(ALGORITHM, 34, 36, REMOVAL));
  }

  @DisplayName("should report the whitespace at the end of the line after a comment")
  @Test
  void reportWhitespaceAfterComment() {
    // WHEN
    final List<CheckError> errors =
        analyze("== A == <!-- a --> \n== B == <!--\nb\n--> <!-- c -->\t\nText");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 18, 19, REMOVAL), new CheckError(ALGORITHM, 49, 50, REMOVAL));
  }

  @DisplayName("should report the whitespace at the end of the line after a behavior switch")
  @Test
  void reportWhitespaceAfterBehaviorSwitch() {
    // WHEN
    final List<CheckError> errors = analyze("== A == __NOTOC__ \n");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 17, 18, REMOVAL));
  }

  @DisplayName("should not report headings without whitespace at the end of their line")
  @Test
  void ignoreHeadingWithoutTrailingWhitespace() {
    // WHEN
    final List<CheckError> errors =
        analyze("== A ==\n== B == <!-- b -->\n== C == __NOTOC__\n==D ==\n \nText  \n== E ==");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report whitespace in comments or headings not rendered")
  @Test
  void ignoreCommentsAndNowiki() {
    // WHEN
    final List<CheckError> errors =
        analyze("<nowiki>\n== A == \n</nowiki>\n<!--\n== B == \n-->\n== C == <!-- c  ");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should remove the whitespace after all the headings")
  @Test
  void globalFix() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis("Test", "== A == \nText \n== B ==\t \n");

    // WHEN
    final String fixedText = algorithm.globalFixes().getFirst().fixedText().apply(analysis);

    // THEN
    Assertions.assertThat(fixedText).isEqualTo("== A ==\nText \n== B ==\n");
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }
}
