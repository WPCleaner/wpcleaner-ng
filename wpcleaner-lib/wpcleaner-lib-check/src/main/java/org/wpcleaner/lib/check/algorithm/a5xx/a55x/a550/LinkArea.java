package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a550;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;

record LinkArea(int begin, int end) {

  private static final char APOSTROPHE = '\'';
  private static final List<Integer> FORMATTING_LENGTHS = List.of(2, 3, 5);

  static LinkArea of(final String text, final InternalLinkElement link) {
    int before = 0;
    while (link.begin() > before && text.charAt(link.begin() - before - 1) == APOSTROPHE) {
      before++;
    }
    int after = 0;
    while (link.end() + after < text.length() && text.charAt(link.end() + after) == APOSTROPHE) {
      after++;
    }
    return before == after && FORMATTING_LENGTHS.contains(before)
        ? new LinkArea(link.begin() - before, link.end() + after)
        : new LinkArea(link.begin(), link.end());
  }
}
