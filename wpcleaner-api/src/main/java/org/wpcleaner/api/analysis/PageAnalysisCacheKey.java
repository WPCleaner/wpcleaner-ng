package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.function.Function;

public final class PageAnalysisCacheKey<T> {

  private final Function<PageAnalysis, T> computation;

  public PageAnalysisCacheKey(final Function<PageAnalysis, T> computation) {
    this.computation = computation;
  }

  T compute(final PageAnalysis analysis) {
    return computation.apply(analysis);
  }
}
