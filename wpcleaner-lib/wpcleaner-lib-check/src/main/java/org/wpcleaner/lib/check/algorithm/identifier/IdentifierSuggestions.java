package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import org.wpcleaner.lib.check.Replacement;

public final class IdentifierSuggestions {

  private static final List<Pattern> SPLITS =
      List.of(Pattern.compile("[,/]"), Pattern.compile("[,/ ]"));
  private static final char UPPER_CASE_X = 'X';

  private IdentifierSuggestions() {}

  public static List<List<String>> splitOnSeparators(final String trimmedValue) {
    return SPLITS.stream().map(split -> Arrays.asList(split.split(trimmedValue))).toList();
  }

  public static List<List<String>> splitCandidates(final String trimmedValue) {
    final List<List<String>> candidates = new ArrayList<>(splitOnSeparators(trimmedValue));
    candidates.add(splitOnLetters(trimmedValue));
    return List.copyOf(candidates);
  }

  public static List<Replacement> distinct(final List<Replacement> replacements) {
    final List<Replacement> distinctReplacements = new ArrayList<>();
    for (final Replacement replacement : replacements) {
      if (distinctReplacements.stream()
          .noneMatch(existing -> existing.text().equals(replacement.text()))) {
        distinctReplacements.add(replacement);
      }
    }
    return List.copyOf(distinctReplacements);
  }

  public static List<String> splitOnLetters(final String value) {
    final List<String> values = new ArrayList<>();
    int index = 0;
    while (index < value.length()) {
      while (index < value.length() && !Character.isDigit(value.charAt(index))) {
        index++;
      }
      final int begin = index;
      while (index < value.length()
          && !Character.isLetter(value.charAt(index))
          && Character.toUpperCase(value.charAt(index)) != UPPER_CASE_X) {
        index++;
      }
      if (index > begin) {
        values.add(value.substring(begin, index));
      }
    }
    return values;
  }
}
