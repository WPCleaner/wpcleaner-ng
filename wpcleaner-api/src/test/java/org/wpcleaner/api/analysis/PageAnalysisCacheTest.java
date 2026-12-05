package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PageAnalysisCacheTest {

  @DisplayName("should compute a cached value only once for a page")
  @Test
  void computeOnce() {
    // GIVEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis("abc");
    final AtomicInteger computations = new AtomicInteger();
    final PageAnalysisCacheKey<Integer> textLength =
        new PageAnalysisCacheKey<>(page -> countLength(page, computations));

    // WHEN
    final int first = analysis.getCached(textLength);
    final int second = analysis.getCached(textLength);

    // THEN
    Assertions.assertThat(first).isEqualTo(3);
    Assertions.assertThat(second).isEqualTo(3);
    Assertions.assertThat(computations).hasValue(1);
  }

  @DisplayName("should not share cached values with the analysis of another text")
  @Test
  void computeAgainForOtherText() {
    // GIVEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis("abc");
    final AtomicInteger computations = new AtomicInteger();
    final PageAnalysisCacheKey<Integer> textLength =
        new PageAnalysisCacheKey<>(page -> countLength(page, computations));
    analysis.getCached(textLength);

    // WHEN
    final int otherLength = analysis.withText("abcde").getCached(textLength);

    // THEN
    Assertions.assertThat(otherLength).isEqualTo(5);
    Assertions.assertThat(computations).hasValue(2);
  }

  private static int countLength(final PageAnalysis analysis, final AtomicInteger computations) {
    computations.incrementAndGet();
    return analysis.getText().length();
  }
}
