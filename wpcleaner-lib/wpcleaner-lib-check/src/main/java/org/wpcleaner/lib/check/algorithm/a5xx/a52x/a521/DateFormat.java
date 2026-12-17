package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a521;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.wpcleaner.api.analysis.Element;

record DateFormat(String format, List<FormatToken> tokens) {

  private static final char QUOTE = '\'';
  private static final String ESCAPED_QUOTE = "''";
  private static final String TEMPLATE_BEGIN = "{{";
  private static final String TEMPLATE_END = "}}";

  DateFormat {
    tokens = List.copyOf(tokens);
  }

  static Optional<DateFormat> parse(final String format) {
    final List<FormatToken> tokens = new ArrayList<>();
    int index = 0;
    while (index < format.length()) {
      final int tokenEnd = parseToken(format, index, tokens);
      if (tokenEnd <= index) {
        return Optional.empty();
      }
      index = tokenEnd;
    }
    return Optional.of(new DateFormat(format, tokens));
  }

  private static int parseToken(
      final String format, final int begin, final List<FormatToken> tokens) {
    final char letter = format.charAt(begin);
    if (format.startsWith(ESCAPED_QUOTE, begin)) {
      tokens.add(new FormatToken.Literal(String.valueOf(QUOTE)));
      return begin + ESCAPED_QUOTE.length();
    }
    if (letter == QUOTE) {
      final int quoteEnd = format.indexOf(QUOTE, begin + 1);
      if (quoteEnd < 0) {
        return begin;
      }
      tokens.add(new FormatToken.Literal(format.substring(begin + 1, quoteEnd)));
      return quoteEnd + 1;
    }
    if (format.startsWith(TEMPLATE_BEGIN, begin)) {
      final int nameEnd = format.indexOf('}', begin);
      if (nameEnd < 0 || !format.startsWith(TEMPLATE_END, nameEnd)) {
        return begin;
      }
      tokens.add(
          new FormatToken.Template(format.substring(begin + TEMPLATE_BEGIN.length(), nameEnd)));
      return nameEnd + TEMPLATE_END.length();
    }
    return DateField.of(letter)
        .map(
            field -> {
              int fieldEnd = begin;
              while (fieldEnd < format.length() && format.charAt(fieldEnd) == letter) {
                fieldEnd++;
              }
              tokens.add(new FormatToken.Field(field, fieldEnd - begin));
              return fieldEnd;
            })
        .orElseGet(
            () -> {
              tokens.add(new FormatToken.Literal(String.valueOf(letter)));
              return begin + 1;
            });
  }

  boolean matches(final PageDates page, final int begin, final int end) {
    final String text = page.text();
    int index = begin;
    int tokenIndex = 0;
    while (index < end) {
      final Optional<Integer> skippedEnd = page.skippedElementAt(index).map(Element::end);
      if (skippedEnd.isPresent()) {
        index = skippedEnd.get();
      } else if (tokenIndex < tokens.size()) {
        final OptionalInt tokenEnd = tokens.get(tokenIndex).match(page, index, end);
        if (tokenEnd.isEmpty()) {
          return false;
        }
        index = tokenEnd.getAsInt();
        tokenIndex++;
      } else if (Character.isWhitespace(text.charAt(index))) {
        index++;
      } else {
        return false;
      }
    }
    return tokenIndex == tokens.size();
  }
}
