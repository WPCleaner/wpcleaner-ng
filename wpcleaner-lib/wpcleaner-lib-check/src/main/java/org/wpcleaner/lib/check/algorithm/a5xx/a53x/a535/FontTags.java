package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a535;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

final class FontTags {

  private static final String COLOR_ATTRIBUTE = "color";

  private FontTags() {}

  static boolean isColoredFont(final CompleteTagElement fontTag) {
    return fontTag.startTag().findAttribute(COLOR_ATTRIBUTE).isPresent();
  }

  static boolean hasOnlyColor(final CompleteTagElement fontTag) {
    return fontTag.startTag().attributes().stream()
        .allMatch(attribute -> COLOR_ATTRIBUTE.equalsIgnoreCase(attribute.name()));
  }

  static Element trimmedContent(final String text, final CompleteTagElement fontTag) {
    final int contentBegin = fontTag.startTag().end();
    final int contentEnd = fontTag.endTag().begin();
    final int begin =
        SkippedCharacters.SPACES_AND_NEW_LINES.forward(text, contentBegin, contentEnd);
    final int end = SkippedCharacters.SPACES_AND_NEW_LINES.backward(text, begin, contentEnd);
    return new TrimmedContent(begin, end);
  }

  private record TrimmedContent(int begin, int end) implements Element {}
}
