package org.wpcleaner.api.repository.cache;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.function.Function;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

public final class WikiCacheKey<T> {

  private final Function<WikiDefinition, T> computation;

  public WikiCacheKey(final Function<WikiDefinition, T> computation) {
    this.computation = computation;
  }

  T compute(final WikiDefinition wiki) {
    return computation.apply(wiki);
  }
}
