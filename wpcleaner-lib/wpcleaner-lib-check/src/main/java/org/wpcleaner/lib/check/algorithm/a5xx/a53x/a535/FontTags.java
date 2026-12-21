package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a535;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;

final class FontTags {

  private static final String COLOR_ATTRIBUTE = "color";
  private static final String TRIMMED_CHARACTERS = "\n ";

  private FontTags() {}

  static boolean isColoredFont(final CompleteTagElement fontTag) {
    return fontTag.startTag().findAttribute(COLOR_ATTRIBUTE).isPresent();
  }

  static boolean hasOnlyColor(final CompleteTagElement fontTag) {
    return fontTag.startTag().attributes().stream()
        .allMatch(attribute -> COLOR_ATTRIBUTE.equalsIgnoreCase(attribute.name()));
  }

  static Element trimmedContent(final String text, final CompleteTagElement fontTag) {
    int begin = fontTag.startTag().end();
    int end = fontTag.endTag().begin();
    while (begin < end && isTrimmed(text.charAt(begin))) {
      begin++;
    }
    while (begin < end && isTrimmed(text.charAt(end - 1))) {
      end--;
    }
    return new TrimmedContent(begin, end);
  }

  private static boolean isTrimmed(final char character) {
    return TRIMMED_CHARACTERS.indexOf(character) >= 0;
  }

  private record TrimmedContent(int begin, int end) implements Element {}
}
