package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class PageAnalysisCache {

  private final Map<PageAnalysisCacheKey<?>, Object> values = new ConcurrentHashMap<>();

  void copyValuesKeptForOtherTexts(final PageAnalysisCache other) {
    other.values.entrySet().stream()
        .filter(entry -> entry.getKey().isKeptForOtherTexts())
        .forEach(entry -> values.put(entry.getKey(), entry.getValue()));
  }

  <T> void store(final PageAnalysisCacheKey<T> key, final T value) {
    if (!key.isKeptForOtherTexts()) {
      throw new IllegalArgumentException("Only values kept for other texts can be stored");
    }
    values.put(key, value);
  }

  @SuppressWarnings("unchecked")
  <T> T get(final PageAnalysisCacheKey<T> key, final PageAnalysis analysis) {
    final Object cached = values.get(key);
    if (cached != null) {
      return (T) cached;
    }
    final T computed = key.compute(analysis);
    final Object previous = values.putIfAbsent(key, computed);
    return previous == null ? computed : (T) previous;
  }
}
