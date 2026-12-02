package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;

public record DeletedArea(int begin, int end) {

  private static final char SPACE = ' ';
  private static final char LINE_END = '\n';

  public static DeletedArea of(final String text, final Element element) {
    final int begin = skipSpacesBackward(text, element.begin());
    final int end = skipSpacesForward(text, element.end());
    final boolean lineBegin = begin == 0 || text.charAt(begin - 1) == LINE_END;
    final boolean lineEnd = end >= text.length() || text.charAt(end) == LINE_END;
    if (!lineBegin || !lineEnd) {
      return new DeletedArea(lineBegin ? begin : element.begin(), lineEnd ? end : element.end());
    }
    return new DeletedArea(begin, Math.min(end + 1, text.length()));
  }

  private static int skipSpacesBackward(final String text, final int index) {
    int begin = index;
    while (begin > 0 && text.charAt(begin - 1) == SPACE) {
      begin--;
    }
    return begin;
  }

  private static int skipSpacesForward(final String text, final int index) {
    int end = index;
    while (end < text.length() && text.charAt(end) == SPACE) {
      end++;
    }
    return end;
  }
}
