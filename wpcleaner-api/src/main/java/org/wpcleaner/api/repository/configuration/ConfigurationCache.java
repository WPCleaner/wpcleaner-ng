package org.wpcleaner.api.repository.configuration;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

public final class ConfigurationCache<T> {

  private final AtomicReference<@Nullable Entry<T>> last = new AtomicReference<>();

  public T get(final List<?> configurations, final Supplier<T> computation) {
    final Entry<T> cached = last.get();
    if (cached != null && cached.isBuiltFrom(configurations)) {
      return cached.value();
    }
    final T computed = computation.get();
    last.set(new Entry<>(List.copyOf(configurations), computed));
    return computed;
  }

  private record Entry<T>(List<?> configurations, T value) {
    @SuppressWarnings({"ReferenceEquality", "PMD.CompareObjectsWithEquals"})
    private boolean isBuiltFrom(final List<?> otherConfigurations) {
      return configurations.size() == otherConfigurations.size()
          && IntStream.range(0, configurations.size())
              .allMatch(index -> configurations.get(index) == otherConfigurations.get(index));
    }
  }
}
