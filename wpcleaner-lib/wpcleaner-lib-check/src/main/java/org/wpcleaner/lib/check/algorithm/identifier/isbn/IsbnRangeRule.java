package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

record IsbnRangeRule(String from, String to, int length) {
  boolean contains(final String digits) {
    return digits.compareTo(from) >= 0 && digits.compareTo(to) <= 0;
  }

  boolean isReserved() {
    return length == 0;
  }
}
