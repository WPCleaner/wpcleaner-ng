package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a103;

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
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm103Test {

  private static final int ALGORITHM = 103;
  private static final String TITLE = "Page";

  @Autowired private CheckAlgorithm103 algorithm;

  @DisplayName("should replace a pipe magic word separating the target from the text")
  @Test
  void replacePipeBeforeText() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(TITLE, "{{!}} [[A{{!}}B]] b");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 9, 14, List.of(new Replacement("|", true))));
  }

  @DisplayName("should report without replacement a pipe magic word after a pipe")
  @Test
  void reportPipeAfterPipe() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(TITLE, "[[A|B{{!}}C]] [[A{{!}}B{{ ! }}C]]");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 5, 10, List.of()),
            new CheckError(ALGORITHM, 17, 22, List.of(new Replacement("|", true))),
            new CheckError(ALGORITHM, 23, 30, List.of()));
  }

  @DisplayName("should not replace automatically a pipe magic word followed by no text")
  @Test
  void replaceManuallyPipeWithoutText() {
    // GIVEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(TITLE, "[[A {{!}} ]]");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 4, 9, List.of(new Replacement("|", false))));
  }

  @DisplayName("should report a pipe magic word in a link inside an image or a template")
  @Test
  void reportLinksInsideImagesAndTemplates() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            TITLE, "[[File:X.jpg|thumb|[[A{{!}}B]]]] {{T|[[A{{!}}B]]}}");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 22, 27, List.of(new Replacement("|", true))),
            new CheckError(ALGORITHM, 40, 45, List.of(new Replacement("|", true))));
  }

  @DisplayName("should not report pipe magic words outside internal links")
  @Test
  void ignorePipesOutsideLinks() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            TITLE, "{{!}} [[A]] {{!}} [[B]] [[File:X.jpg|thumb{{!}}left]] {{T|a{{!}}b}}");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should mark as false positives pipe magic words inside a transclusion in a link")
  @Test
  void markPipesInsideTransclusionsAsFalsePositives() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            TITLE, "[[A|{{T|x{{!}}y}}]] [[A|{{#if:x|a{{!}}b}}]] [[A|{{{1|a{{!}}b}}}]]");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(falsePositive(9, 14), falsePositive(33, 38), falsePositive(54, 59));
  }

  @DisplayName("should replace the pipe magic words that can be replaced")
  @Test
  void replaceAllPipes() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            TITLE, "[[A{{!}}B]] [[C|D{{!}}E]] [[F {{!}}]] [[A|{{T|x{{!}}y}}]]");
    final GlobalFix fix = algorithm.globalFixes().getFirst();

    // WHEN
    final String fixedText = fix.fixedText().apply(analysis);

    // THEN
    Assertions.assertThat(fixedText).isEqualTo("[[A|B]] [[C|D{{!}}E]] [[F |]] [[A|{{T|x{{!}}y}}]]");
  }

  private static CheckError falsePositive(final int begin, final int end) {
    return new CheckError(
        ALGORITHM, begin, end, CheckErrorStatus.FALSE_POSITIVE, List.of(), List.of());
  }
}
