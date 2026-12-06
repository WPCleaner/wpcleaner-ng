package org.wpcleaner.lib.check.algorithm.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.wpcleaner.lib.check.Replacement;

public final class IsbnSuggestions {

  private static final List<Pattern> SPLITS =
      List.of(Pattern.compile("[,/]"), Pattern.compile("[,/ ]"));
  private static final char UPPER_CASE_X = 'X';

  private IsbnSuggestions() {}

  public static List<Replacement> of(final IsbnElement isbn) {
    final List<Replacement> replacements = new ArrayList<>();
    if (!isbn.isTemplateParameter()) {
      suggest(isbn, List.of(isbn.value()), false).ifPresent(replacements::add);
      return List.copyOf(replacements);
    }
    final String trimmedValue = isbn.value().trim();
    for (final Pattern split : SPLITS) {
      final List<String> values = Arrays.asList(split.split(trimmedValue));
      suggest(isbn, values, values.size() == 1).ifPresent(replacements::add);
    }
    suggest(isbn, splitOnLetters(trimmedValue), false).ifPresent(replacements::add);
    return distinct(replacements);
  }

  public static List<List<String>> splitCandidates(final String trimmedValue) {
    final List<List<String>> candidates = new ArrayList<>();
    for (final Pattern split : SPLITS) {
      candidates.add(Arrays.asList(split.split(trimmedValue)));
    }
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

  private static List<String> splitOnLetters(final String value) {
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

  private static Optional<Replacement> suggest(
      final IsbnElement isbn, final List<String> rawValues, final boolean automatic) {
    final List<String> values =
        rawValues.stream()
            .filter(value -> !value.isBlank())
            .map(value -> SuggestedValue.clean(isbn, value))
            .filter(value -> !value.isBlank())
            .toList();
    if (values.isEmpty()
        || values.stream().anyMatch(value -> !IsbnValues.hasIsbnLength(IsbnValues.clean(value)))) {
      return Optional.empty();
    }
    if (values.size() == 1) {
      return suggestOne(isbn, values.getFirst(), automatic);
    }
    return SeveralValues.suggest(isbn, values);
  }

  private static Optional<Replacement> suggestOne(
      final IsbnElement isbn, final String value, final boolean automatic) {
    if (value.equals(isbn.value())) {
      return Optional.empty();
    }
    if (!isbn.isTemplateParameter()) {
      return Optional.of(new Replacement(IsbnValues.PREFIX_WITH_SPACE + value, false));
    }
    return Optional.of(
        new Replacement(
            value,
            automatic && IsbnValues.isValid(value) && IsbnValues.hasOnlyIsbnCharacters(value)));
  }
}
