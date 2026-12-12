package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierElement;

record PmidElement(
    int begin,
    int end,
    String value,
    boolean valid,
    boolean correct,
    @Nullable TemplateElement template)
    implements IdentifierElement {

  static final String PREFIX = "PMID";
  static final String INCORRECT_CHARACTERS = "- :‐\t—=–\n";

  static boolean isDigit(final char character) {
    return character >= '0' && character <= '9';
  }

  static boolean isNumber(final String value) {
    return !value.isEmpty() && value.chars().allMatch(character -> isDigit((char) character));
  }
}
