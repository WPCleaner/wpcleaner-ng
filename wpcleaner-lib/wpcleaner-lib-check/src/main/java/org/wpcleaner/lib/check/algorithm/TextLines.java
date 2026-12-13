package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public final class TextLines {

  private static final char NEW_LINE = '\n';
  private static final char SPACE = ' ';

  private TextLines() {}

  public static int findLineEnd(final String text, final int from) {
    final int newLine = text.indexOf(NEW_LINE, from);
    return newLine < 0 ? text.length() : newLine;
  }

  public static boolean isLineBeginIgnoringSpaces(final String text, final int index) {
    int previous = index;
    while (previous > 0 && text.charAt(previous - 1) == SPACE) {
      previous--;
    }
    return previous == 0 || text.charAt(previous - 1) == NEW_LINE;
  }
}
