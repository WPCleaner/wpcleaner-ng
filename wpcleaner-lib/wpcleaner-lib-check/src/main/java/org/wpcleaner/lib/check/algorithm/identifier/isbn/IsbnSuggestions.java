package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierSuggestions;
import org.wpcleaner.lib.check.algorithm.identifier.SeveralValues;

public final class IsbnSuggestions {

  private IsbnSuggestions() {}

  public static List<Replacement> of(final IsbnElement isbn) {
    final List<Replacement> replacements = new ArrayList<>();
    if (!isbn.isTemplateParameter()) {
      suggest(isbn, List.of(isbn.value()), false).ifPresent(replacements::add);
      return List.copyOf(replacements);
    }
    final String trimmedValue = isbn.value().trim();
    for (final List<String> values : IdentifierSuggestions.splitOnSeparators(trimmedValue)) {
      suggest(isbn, values, values.size() == 1).ifPresent(replacements::add);
    }
    suggest(isbn, IdentifierSuggestions.splitOnLetters(trimmedValue), false)
        .ifPresent(replacements::add);
    return IdentifierSuggestions.distinct(replacements);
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
    return SeveralValues.suggest(isbn.template(), isbn.begin(), values);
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
