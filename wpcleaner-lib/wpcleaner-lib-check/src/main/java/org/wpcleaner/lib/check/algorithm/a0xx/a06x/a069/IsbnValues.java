package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Locale;
import java.util.Optional;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnElement;

final class IsbnValues {

  static final String PREFIX = "ISBN";
  static final String PREFIX_WITH_SPACE = PREFIX + " ";
  static final int ISBN_10_LENGTH = 10;
  static final int ISBN_13_LENGTH = 13;

  private IsbnValues() {}

  static String clean(final String value) {
    final StringBuilder number = new StringBuilder();
    final String upperCaseValue = value.toUpperCase(Locale.ROOT);
    for (int index = 0; index < upperCaseValue.length(); index++) {
      if (IsbnElement.POSSIBLE_CHARACTERS.indexOf(upperCaseValue.charAt(index)) >= 0) {
        number.append(upperCaseValue.charAt(index));
      }
    }
    return number.toString();
  }

  static boolean hasIsbnLength(final String number) {
    return number.length() == ISBN_10_LENGTH || number.length() == ISBN_13_LENGTH;
  }

  static boolean isValid(final String value) {
    final String number = clean(value);
    return hasIsbnLength(number)
        && IsbnElement.computeChecksum(number)
            .filter(checksum -> checksum == number.charAt(number.length() - 1))
            .isPresent();
  }

  static Optional<TemplateParameter> findParameter(final IsbnElement isbn) {
    final TemplateElement template = isbn.template();
    if (template == null) {
      return Optional.empty();
    }
    return template.parameters().stream()
        .filter(parameter -> parameter.begin() <= isbn.begin() && isbn.begin() < parameter.end())
        .findFirst();
  }

  static boolean hasOnlyIsbnCharacters(final String value) {
    return value
        .chars()
        .allMatch(
            character ->
                IsbnElement.POSSIBLE_CHARACTERS.indexOf(character) >= 0
                    || IsbnElement.EXTRA_CHARACTERS.indexOf(character) >= 0);
  }
}
