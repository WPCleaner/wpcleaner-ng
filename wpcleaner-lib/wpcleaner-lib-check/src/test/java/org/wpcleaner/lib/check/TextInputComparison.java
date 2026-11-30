package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Objects;
import java.util.function.Function;
import org.assertj.core.api.recursive.comparison.RecursiveComparisonConfiguration;

public final class TextInputComparison {

  private static final String SAMPLE_VALUE = "Sample value";

  public static final RecursiveComparisonConfiguration BY_REPLACEMENT =
      RecursiveComparisonConfiguration.builder()
          .withEqualsForType(TextInputComparison::sameReplacement, functionClass())
          .build();

  private TextInputComparison() {}

  @SuppressWarnings("unchecked")
  private static Class<Function<String, String>> functionClass() {
    return (Class<Function<String, String>>) (Class<?>) Function.class;
  }

  private static boolean sameReplacement(
      final Function<String, String> actual, final Function<String, String> expected) {
    return Objects.equals(actual.apply(SAMPLE_VALUE), expected.apply(SAMPLE_VALUE));
  }
}
