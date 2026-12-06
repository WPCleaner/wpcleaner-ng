package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;

record IsbnRange(String prefix, String agency, List<IsbnRangeRule> rules) {

  private static final int RULE_DIGITS = 7;
  private static final char PADDING_DIGIT = '0';
  private static final String PREFIX_SEPARATOR = "-";

  IsbnRange {
    rules = List.copyOf(rules);
  }

  boolean matches(final String isbn) {
    return isbn.startsWith(cleanPrefix());
  }

  Optional<IsbnRangeRule> findRule(final String isbn) {
    final String suffix = isbn.substring(cleanPrefix().length());
    final String digits =
        suffix.length() >= RULE_DIGITS
            ? suffix.substring(0, RULE_DIGITS)
            : suffix + String.valueOf(PADDING_DIGIT).repeat(RULE_DIGITS - suffix.length());
    return rules.stream().filter(rule -> rule.contains(digits)).findFirst();
  }

  private String cleanPrefix() {
    return prefix.replace(PREFIX_SEPARATOR, "");
  }
}
