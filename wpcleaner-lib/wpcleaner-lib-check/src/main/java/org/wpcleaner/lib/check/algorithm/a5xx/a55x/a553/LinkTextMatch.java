package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a553;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

final class LinkTextMatch {

  private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
  private static final Pattern SEPARATORS = Pattern.compile("[\\s_\\-]+");
  private static final char TYPOGRAPHIC_APOSTROPHE = '\u2019';
  private static final char APOSTROPHE = '\'';
  private static final char SPACE = ' ';
  private static final char PARENTHESIS = '(';
  private static final char COMMA = ',';
  private static final int MINIMUM_PARTIAL_LENGTH = 5;

  private LinkTextMatch() {}

  static boolean isNaturalText(final String target, final String text) {
    return matches(simplify(target), simplify(text));
  }

  private static boolean matches(final String target, final String text) {
    if (target.equals(text)) {
      return true;
    }
    final int parenthesis = target.indexOf(PARENTHESIS);
    final int comma = target.indexOf(COMMA);
    if (matchesBefore(target, parenthesis, text) || matchesBefore(target, comma, text)) {
      return true;
    }
    return parenthesis < 0
        && comma < 0
        && text.length() >= MINIMUM_PARTIAL_LENGTH
        && matchesFromWord(target, text);
  }

  private static boolean matchesBefore(
      final String target, final int separator, final String text) {
    return separator > 0 && matches(target.substring(0, separator).strip(), text);
  }

  private static boolean matchesFromWord(final String target, final String text) {
    int wordBegin = 0;
    while (wordBegin >= 0) {
      if (target.startsWith(text, wordBegin)) {
        return true;
      }
      final int space = target.indexOf(SPACE, wordBegin);
      wordBegin = space < 0 ? space : space + 1;
    }
    return false;
  }

  private static String simplify(final String value) {
    final String withoutDiacritics =
        DIACRITICS.matcher(Normalizer.normalize(value, Normalizer.Form.NFD)).replaceAll("");
    return SEPARATORS
        .matcher(withoutDiacritics.toUpperCase(Locale.ROOT))
        .replaceAll(String.valueOf(SPACE))
        .replace(TYPOGRAPHIC_APOSTROPHE, APOSTROPHE)
        .strip();
  }
}
