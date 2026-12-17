package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a521;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
import java.util.Optional;

enum DateField {
  DAY('d', 31),
  MONTH('M', 12),
  YEAR('y', 9999);

  private static final int SHORT_LENGTH = 1;
  private static final int PADDED_LENGTH = 2;
  private static final int MAX_YEAR_DIGITS = 4;
  private static final char ZERO = '0';

  private final char letter;
  private final int maximum;

  DateField(final char letter, final int maximum) {
    this.letter = letter;
    this.maximum = maximum;
  }

  static Optional<DateField> of(final char letter) {
    return Arrays.stream(values()).filter(field -> field.letter == letter).findFirst();
  }

  boolean isWrittenAsName(final int length) {
    return this == MONTH && length > PADDED_LENGTH;
  }

  boolean accepts(final int length, final String digits) {
    if (this == YEAR) {
      return length <= PADDED_LENGTH
          ? digits.length() == PADDED_LENGTH
          : digits.length() <= MAX_YEAR_DIGITS && digits.charAt(0) != ZERO;
    }
    if (isWrittenAsName(length)) {
      return false;
    }
    final boolean lengthAccepted =
        length == SHORT_LENGTH
            ? digits.length() <= PADDED_LENGTH && digits.charAt(0) != ZERO
            : digits.length() == PADDED_LENGTH;
    return lengthAccepted && isInRange(Integer.parseInt(digits));
  }

  private boolean isInRange(final int value) {
    return value > 0 && value <= maximum;
  }
}
