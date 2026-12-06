package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a106;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierSuggestions;
import org.wpcleaner.lib.check.algorithm.identifier.SeveralValues;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnElement;

final class IssnSuggestions {

  private static final String STRIPPED_CHARACTERS = " ():./,";
  private static final char TAG_START = '<';
  private static final Pattern COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);

  private IssnSuggestions() {}

  static List<Replacement> of(final IssnElement issn) {
    if (!issn.isTemplateParameter()) {
      return List.of();
    }
    final List<Replacement> replacements = new ArrayList<>();
    for (final List<String> values : IdentifierSuggestions.splitCandidates(issn.value().trim())) {
      suggest(issn, values).ifPresent(replacements::add);
    }
    return IdentifierSuggestions.distinct(replacements);
  }

  private static Optional<Replacement> suggest(
      final IssnElement issn, final List<String> rawValues) {
    final List<String> values =
        rawValues.stream().map(IssnSuggestions::clean).filter(value -> !value.isBlank()).toList();
    if (values.isEmpty()
        || values.stream()
            .anyMatch(
                value ->
                    cleanNumber(value).length() != IssnElement.ISSN_LENGTH || hasMarkup(value))) {
      return Optional.empty();
    }
    if (values.size() > 1) {
      return SeveralValues.suggest(issn.template(), issn.begin(), values);
    }
    return Optional.of(new Replacement(values.getFirst(), false));
  }

  private static String clean(final String rawValue) {
    String value = stripLeading(rawValue);
    if (value.toUpperCase(Locale.ROOT).startsWith(IssnElement.PREFIX)) {
      value = stripLeading(value.substring(IssnElement.PREFIX.length()));
    }
    int end = value.length();
    while (end > 0 && STRIPPED_CHARACTERS.indexOf(value.charAt(end - 1)) >= 0) {
      end--;
    }
    return value.substring(0, end);
  }

  private static String stripLeading(final String value) {
    int begin = 0;
    while (begin < value.length() && STRIPPED_CHARACTERS.indexOf(value.charAt(begin)) >= 0) {
      begin++;
    }
    return value.substring(begin);
  }

  private static boolean hasMarkup(final String value) {
    return removeComments(value).indexOf(TAG_START) >= 0;
  }

  private static String removeComments(final String value) {
    return COMMENT.matcher(value).replaceAll("");
  }

  static String cleanNumber(final String value) {
    final String withoutComments = removeComments(value);
    final StringBuilder number = new StringBuilder();
    for (int index = 0; index < withoutComments.length(); index++) {
      if (IssnElement.POSSIBLE_CHARACTERS.indexOf(withoutComments.charAt(index)) >= 0) {
        number.append(withoutComments.charAt(index));
      }
    }
    return number.toString();
  }
}
