package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a101;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

record OrdinalSuffixes(List<String> suffixes, Map<String, String> replacements) {

  private static final List<String> ENGLISH_SUFFIXES = List.of("nd", "rd", "st", "th");
  private static final String PARAMETER_SUFFIXES = "templates";
  private static final String PARAMETER_REPLACEMENTS = "replacements";
  private static final char REPLACEMENT_SEPARATOR = '=';

  OrdinalSuffixes {
    suffixes = List.copyOf(suffixes);
    replacements = Map.copyOf(replacements);
  }

  static OrdinalSuffixes of(final CheckAlgorithmConfiguration configuration) {
    final Map<String, String> replacements = new HashMap<>();
    configuration
        .getUnsplitStrings(PARAMETER_REPLACEMENTS)
        .forEach(
            line -> {
              final int separator = line.indexOf(REPLACEMENT_SEPARATOR);
              final String replacement = line.substring(separator + 1).trim();
              if (separator >= 0 && !replacement.isEmpty()) {
                replacements.put(line.substring(0, separator).trim(), replacement);
              }
            });
    return new OrdinalSuffixes(
        Stream.concat(
                configuration.getStrings(PARAMETER_SUFFIXES).stream().map(String::trim),
                ENGLISH_SUFFIXES.stream())
            .filter(suffix -> !suffix.isEmpty())
            .toList(),
        replacements);
  }

  boolean isSuffix(final String text) {
    return suffixes.stream().anyMatch(text::equalsIgnoreCase);
  }

  Optional<String> findReplacement(final String ordinal) {
    return Optional.ofNullable(replacements.get(ordinal));
  }
}
