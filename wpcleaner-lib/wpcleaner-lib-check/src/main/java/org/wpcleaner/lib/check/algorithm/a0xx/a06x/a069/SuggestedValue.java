package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Locale;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnElement;

final class SuggestedValue {

  private static final String STRIPPED_CHARACTERS = " ():./";
  private static final int NUMBER_PREFIX_DIGITS = 2;
  private static final char LOWER_CASE_X = 'x';
  private static final char UPPER_CASE_X = 'X';

  private SuggestedValue() {}

  static String clean(final IsbnElement isbn, final String rawValue) {
    String value = stripLeading(rawValue);
    if (isbn.isTemplateParameter()
        && value.toUpperCase(Locale.ROOT).startsWith(IsbnValues.PREFIX)) {
      value = stripLeading(value.substring(IsbnValues.PREFIX.length()));
    }
    if (NumberPrefix.isPrefixed(IsbnValues.clean(value))) {
      value = removeNumberPrefix(value);
    }
    if (IsbnValues.clean(value).length() == IsbnValues.ISBN_10_LENGTH
        && value.endsWith(String.valueOf(LOWER_CASE_X))) {
      value = value.replace(LOWER_CASE_X, UPPER_CASE_X);
    }
    return stripTrailing(stripLeading(value));
  }

  private static String removeNumberPrefix(final String value) {
    int digitCount = 0;
    int index = 0;
    while (index < value.length() && digitCount <= NUMBER_PREFIX_DIGITS) {
      final char character = value.charAt(index);
      if (Character.isLetter(character)) {
        return value;
      }
      if (Character.isDigit(character)) {
        digitCount++;
      }
      if (digitCount <= NUMBER_PREFIX_DIGITS) {
        index++;
      }
    }
    return value.substring(index);
  }

  private static String stripLeading(final String value) {
    int begin = 0;
    while (begin < value.length() && STRIPPED_CHARACTERS.indexOf(value.charAt(begin)) >= 0) {
      begin++;
    }
    return value.substring(begin);
  }

  private static String stripTrailing(final String value) {
    int end = value.length();
    while (end > 0 && STRIPPED_CHARACTERS.indexOf(value.charAt(end - 1)) >= 0) {
      end--;
    }
    return value.substring(0, end);
  }
}
