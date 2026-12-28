package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a555;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.tag.ClosedTagElement;

record Word(int begin, int end) {

  static Word around(final String text, final ClosedTagElement nowiki) {
    int begin = nowiki.begin();
    while (begin > 0 && Character.isLetter(text.charAt(begin - 1))) {
      begin--;
    }
    int end = nowiki.end();
    while (end < text.length() && Character.isLetter(text.charAt(end))) {
      end++;
    }
    return new Word(begin, end);
  }
}
