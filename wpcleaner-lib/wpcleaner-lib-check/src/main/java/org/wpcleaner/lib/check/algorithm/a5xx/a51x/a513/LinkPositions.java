package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;

record LinkPositions(ExternalLinkElement link, int urlEnd, int textBegin, int closeBracket) {

  static LinkPositions of(
      final String text, final ExternalLinkElement link, final String linkText) {
    final int closeBracket = link.end() - 1;
    final int textBegin = closeBracket - linkText.length();
    int urlEnd = textBegin;
    while (urlEnd > link.begin() + 1 && isSpace(text.charAt(urlEnd - 1))) {
      urlEnd--;
    }
    return new LinkPositions(link, urlEnd, textBegin, closeBracket);
  }

  static boolean isSpace(final char character) {
    return Character.getType(character) == Character.SPACE_SEPARATOR;
  }
}
