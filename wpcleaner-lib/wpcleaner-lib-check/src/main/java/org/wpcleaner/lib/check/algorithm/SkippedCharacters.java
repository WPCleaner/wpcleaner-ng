package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public enum SkippedCharacters {
  WHITESPACE,
  SPACES,
  NEW_LINES,
  SPACES_AND_TABS,
  SPACES_AND_NEW_LINES;

  private static final char SPACE = ' ';
  private static final char NEW_LINE = '\n';
  private static final char TAB = '\t';

  public int forward(final String text, final int begin) {
    return forward(text, begin, text.length());
  }

  public int forward(final String text, final int begin, final int end) {
    int index = begin;
    while (index < end && matches(text.charAt(index))) {
      index++;
    }
    return index;
  }

  public int backward(final String text, final int end) {
    return backward(text, 0, end);
  }

  public int backward(final String text, final int begin, final int end) {
    int index = end;
    while (index > begin && matches(text.charAt(index - 1))) {
      index--;
    }
    return index;
  }

  private boolean matches(final char character) {
    return switch (this) {
      case WHITESPACE -> Character.isWhitespace(character);
      case SPACES -> character == SPACE;
      case NEW_LINES -> character == NEW_LINE;
      case SPACES_AND_TABS -> character == SPACE || character == TAB;
      case SPACES_AND_NEW_LINES -> character == SPACE || character == NEW_LINE;
    };
  }
}
