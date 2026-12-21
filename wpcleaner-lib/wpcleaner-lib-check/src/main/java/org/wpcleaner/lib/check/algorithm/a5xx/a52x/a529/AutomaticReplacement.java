package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a529;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

record AutomaticReplacement(String templateName, String prefix, String suffix) {

  private static final String PARAMETER_AUTOMATIC = "automatic";
  private static final String FIELD_TEMPLATE = "template";
  private static final String FIELD_PREFIX = "prefix";
  private static final String FIELD_SUFFIX = "suffix";
  private static final String NO_TEXT = "";
  private static final String CHARACTERS_BEFORE_ISBN = " \n";
  private static final String CHARACTERS_AFTER_ISBN = " \n.,;<";

  static List<AutomaticReplacement> read(final CheckAlgorithmConfiguration configuration) {
    return configuration
        .getFieldValues(PARAMETER_AUTOMATIC, List.of(FIELD_TEMPLATE, FIELD_PREFIX, FIELD_SUFFIX))
        .stream()
        .filter(fields -> fields.containsKey(FIELD_TEMPLATE))
        .map(
            fields ->
                new AutomaticReplacement(
                    fields.get(FIELD_TEMPLATE),
                    fields.getOrDefault(FIELD_PREFIX, NO_TEXT),
                    fields.getOrDefault(FIELD_SUFFIX, NO_TEXT)))
        .toList();
  }

  Optional<ReplacedArea> findArea(final String text, final MagicLinkElement isbn) {
    final Optional<Integer> begin = findBegin(text, isbn.begin());
    final Optional<Integer> end = findEnd(text, isbn.end());
    if (begin.isEmpty() || end.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(new ReplacedArea(begin.get(), end.get()));
  }

  private Optional<Integer> findBegin(final String text, final int isbnBegin) {
    if (prefix.isEmpty()) {
      final boolean afterSeparator =
          isbnBegin == 0 || CHARACTERS_BEFORE_ISBN.indexOf(text.charAt(isbnBegin - 1)) >= 0;
      return afterSeparator ? Optional.of(isbnBegin) : Optional.empty();
    }
    final int prefixEnd = SkippedCharacters.SPACES.backward(text, isbnBegin);
    final int prefixBegin = prefixEnd - prefix.length();
    return text.startsWith(prefix, prefixBegin) ? Optional.of(prefixBegin) : Optional.empty();
  }

  private Optional<Integer> findEnd(final String text, final int isbnEnd) {
    if (suffix.isEmpty()) {
      final boolean beforeSeparator =
          isbnEnd == text.length() || CHARACTERS_AFTER_ISBN.indexOf(text.charAt(isbnEnd)) >= 0;
      return beforeSeparator ? Optional.of(isbnEnd) : Optional.empty();
    }
    final int suffixBegin = SkippedCharacters.SPACES.forward(text, isbnEnd);
    return text.startsWith(suffix, suffixBegin)
        ? Optional.of(suffixBegin + suffix.length())
        : Optional.empty();
  }

  record ReplacedArea(int begin, int end) {}
}
