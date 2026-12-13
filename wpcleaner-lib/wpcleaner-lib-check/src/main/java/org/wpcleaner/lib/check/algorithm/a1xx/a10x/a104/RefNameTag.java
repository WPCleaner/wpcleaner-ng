package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a104;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;

record RefNameTag(int begin, int nameEnd, int end) {

  private static final String REF = "ref";
  private static final String NAME = "name";
  private static final String TAG_LIMITS = "\n<>";
  private static final char TAG_END = '>';

  static Optional<RefNameTag> find(final String text, final int begin) {
    final int refBegin = skipWhitespace(text, begin + 1);
    final int refEnd = refBegin + REF.length();
    if (!text.regionMatches(true, refBegin, REF, 0, REF.length())
        || refEnd >= text.length()
        || !Character.isWhitespace(text.charAt(refEnd))) {
      return Optional.empty();
    }
    final int nameBegin = skipWhitespace(text, refEnd);
    if (!text.regionMatches(true, nameBegin, NAME, 0, NAME.length())) {
      return Optional.empty();
    }
    final int nameEnd = nameBegin + NAME.length();
    return Optional.of(new RefNameTag(begin, nameEnd, findEnd(text, nameEnd)));
  }

  String original(final String text) {
    return text.substring(begin, end);
  }

  String beforeValue(final String text) {
    return text.substring(begin, nameEnd);
  }

  boolean isClosed(final String text) {
    return text.charAt(end - 1) == TAG_END;
  }

  private static int findEnd(final String text, final int nameEnd) {
    int limit = nameEnd;
    while (limit < text.length() && TAG_LIMITS.indexOf(text.charAt(limit)) < 0) {
      limit++;
    }
    if (limit >= text.length() || text.charAt(limit) == '\n') {
      return nameEnd;
    }
    return text.charAt(limit) == TAG_END ? limit + 1 : limit;
  }

  private static int skipWhitespace(final String text, final int begin) {
    int index = begin;
    while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
      index++;
    }
    return index;
  }
}
