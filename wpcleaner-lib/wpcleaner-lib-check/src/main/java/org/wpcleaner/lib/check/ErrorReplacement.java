package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;

public record ErrorReplacement(CheckError error, String text) {

  public static String applyAll(final String text, final List<ErrorReplacement> replacements) {
    final StringBuilder fixedText = new StringBuilder(text);
    int limit = fixedText.length();
    for (final ErrorReplacement replacement :
        replacements.stream()
            .sorted(
                Comparator.comparingInt((ErrorReplacement each) -> each.error().begin()).reversed())
            .toList()) {
      if (replacement.error().end() <= limit) {
        fixedText.replace(
            replacement.error().begin(), replacement.error().end(), replacement.text());
        limit = replacement.error().begin();
      }
    }
    return fixedText.toString();
  }
}
