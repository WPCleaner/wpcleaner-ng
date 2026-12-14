package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.function.Function;

public final class PageAnalysisCacheKey<T> {

  private enum Lifetime {
    TEXT,
    PAGE
  }

  private final Function<PageAnalysis, T> computation;
  private final Lifetime lifetime;

  public PageAnalysisCacheKey(final Function<PageAnalysis, T> computation) {
    this(computation, Lifetime.TEXT);
  }

  private PageAnalysisCacheKey(
      final Function<PageAnalysis, T> computation, final Lifetime lifetime) {
    this.computation = computation;
    this.lifetime = lifetime;
  }

  public static <T> PageAnalysisCacheKey<T> keptForOtherTexts(
      final Function<PageAnalysis, T> computation) {
    return new PageAnalysisCacheKey<>(computation, Lifetime.PAGE);
  }

  T compute(final PageAnalysis analysis) {
    return computation.apply(analysis);
  }

  boolean isKeptForOtherTexts() {
    return lifetime == Lifetime.PAGE;
  }
}
