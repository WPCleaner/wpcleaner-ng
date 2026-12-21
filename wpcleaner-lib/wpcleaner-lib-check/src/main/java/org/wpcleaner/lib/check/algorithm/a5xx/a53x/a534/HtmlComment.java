package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

final class HtmlComment {

  private static final String START = "<!--";
  private static final String END = "-->";
  private static final String ESCAPED_START = "< !--";
  private static final String ESCAPED_END = "-- >";

  private HtmlComment() {}

  static String of(final String text) {
    return START
        + " "
        + text.strip().replace(START, ESCAPED_START).replace(END, ESCAPED_END)
        + " "
        + END;
  }
}
