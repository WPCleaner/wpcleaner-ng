package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a553;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;

record NowikiAfterLink(InternalLinkElement link, int tagEnd, int end) {

  static NowikiAfterLink of(
      final String text, final InternalLinkElement link, final ClosedTagElement nowiki) {
    int end = nowiki.end();
    while (end < text.length() && Character.isLetter(text.charAt(end))) {
      end++;
    }
    return new NowikiAfterLink(link, nowiki.end(), end);
  }
}
