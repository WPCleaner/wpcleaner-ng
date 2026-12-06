package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;

public record NumberPrefix(String prefix, int isbnLength) {

  public static final List<NumberPrefix> ALL =
      List.of(
          new NumberPrefix("10", IsbnValues.ISBN_10_LENGTH),
          new NumberPrefix("13", IsbnValues.ISBN_13_LENGTH));

  public static boolean isPrefixed(final String number) {
    return ALL.stream().anyMatch(numberPrefix -> numberPrefix.prefixes(number));
  }

  public boolean prefixes(final String number) {
    return number.length() == prefix.length() + isbnLength && number.startsWith(prefix);
  }
}
