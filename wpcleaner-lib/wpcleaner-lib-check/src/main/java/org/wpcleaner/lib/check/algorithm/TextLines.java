package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.comment.CommentElement;

public final class TextLines {

  private static final char NEW_LINE = '\n';
  private static final char SPACE = ' ';

  private TextLines() {}

  public static int findLineEnd(final String text, final int from) {
    final int newLine = text.indexOf(NEW_LINE, from);
    return newLine < 0 ? text.length() : newLine;
  }

  public static int findContentEndBeforeComments(
      final String text,
      final List<CommentElement> comments,
      final int lineBegin,
      final int lineEnd) {
    int contentEnd = SkippedCharacters.SPACES_AND_TABS.backward(text, lineBegin, lineEnd);
    boolean commentFound = true;
    while (commentFound) {
      commentFound = false;
      for (final CommentElement comment : comments) {
        if (comment.begin() < contentEnd && comment.end() >= contentEnd) {
          contentEnd = SkippedCharacters.SPACES_AND_TABS.backward(text, lineBegin, comment.begin());
          commentFound = true;
        }
      }
    }
    return contentEnd;
  }

  public static boolean isLineBegin(final String text, final int index) {
    return index == 0 || text.charAt(index - 1) == NEW_LINE;
  }

  public static boolean isLineBeginIgnoringSpaces(final String text, final int index) {
    int previous = index;
    while (previous > 0 && text.charAt(previous - 1) == SPACE) {
      previous--;
    }
    return isLineBegin(text, previous);
  }
}
