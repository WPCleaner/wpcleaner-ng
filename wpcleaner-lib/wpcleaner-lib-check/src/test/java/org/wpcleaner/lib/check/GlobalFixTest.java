package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;

class GlobalFixTest {

  @DisplayName("should apply the first replacement of each error, ignoring overlapping errors")
  @Test
  void applyFirstReplacements() {
    // GIVEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis("Paris", "abcdefgh");
    final GlobalFix fix =
        GlobalFix.firstReplacements(
            "Label",
            _ ->
                List.of(
                    new CheckError(0, 0, 1, List.of(new Replacement("A", false))),
                    new CheckError(
                        0,
                        2,
                        4,
                        List.of(new Replacement("CD", false), new Replacement("X", false))),
                    new CheckError(0, 3, 5, List.of(new Replacement("Y", false))),
                    new CheckError(0, 5, 6, List.of(new Information("F"))),
                    new CheckError(0, 6, 8, List.of(new Replacement("GH", false)))));

    // WHEN
    final String fixedText = fix.fixedText().apply(analysis);

    // THEN
    Assertions.assertThat(fixedText).isEqualTo("AbcYfGH");
  }

  @DisplayName("should not apply the replacements of false positives")
  @Test
  void ignoreFalsePositives() {
    // GIVEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis("Paris", "abcd");
    final GlobalFix fix =
        GlobalFix.firstReplacements(
            "Label",
            _ ->
                List.of(
                    new CheckError(0, 0, 1, List.of(new Replacement("A", false))),
                    new CheckError(
                        0,
                        2,
                        3,
                        CheckErrorStatus.FALSE_POSITIVE,
                        List.of(new Replacement("C", false)),
                        List.of())));

    // WHEN
    final String fixedText = fix.fixedText().apply(analysis);

    // THEN
    Assertions.assertThat(fixedText).isEqualTo("Abcd");
  }
}
