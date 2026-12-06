package org.wpcleaner.lib.check.algorithm.identifier.issn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierElement;

public record IssnElement(
    int begin,
    int end,
    String value,
    String number,
    boolean valid,
    boolean correct,
    boolean helpRequested,
    @Nullable TemplateElement template)
    implements IdentifierElement {

  public static final String PREFIX = "ISSN";
  public static final String POSSIBLE_CHARACTERS = "0123456789Xx";
  public static final int ISSN_LENGTH = 8;
  static final char SEPARATOR = '-';
  static final String OTHER_DASHES = "‐—–";
  static final String INCORRECT_CHARACTERS = OTHER_DASHES + ":\t=# \u00A0";

  private static final int CHECKSUM_MODULUS = 11;
  private static final int CHECKSUM_X = 10;

  public static Optional<Character> computeChecksum(final String number) {
    if (number.length() != ISSN_LENGTH) {
      return Optional.empty();
    }
    int sum = 0;
    for (int index = 0; index < ISSN_LENGTH - 1; index++) {
      final char digit = number.charAt(index);
      if (!Character.isDigit(digit)) {
        return Optional.empty();
      }
      sum += (ISSN_LENGTH - index) * (digit - '0');
    }
    final int checksum = (CHECKSUM_MODULUS - sum % CHECKSUM_MODULUS) % CHECKSUM_MODULUS;
    return Optional.of(checksum < CHECKSUM_X ? (char) ('0' + checksum) : 'X');
  }
}
