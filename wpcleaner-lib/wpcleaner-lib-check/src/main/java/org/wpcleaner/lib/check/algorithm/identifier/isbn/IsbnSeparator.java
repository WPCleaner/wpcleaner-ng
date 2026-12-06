package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;

record IsbnSeparator(
    int end,
    boolean correct,
    @Nullable InternalLinkElement internalLink,
    @Nullable ExternalLinkElement externalLink) {

  static final String INTERNAL_LINK_BEGIN = "[[";
  static final String INTERNAL_LINK_END = "]]";

  int extendEnd(final String text, final int begin, final int numberEnd) {
    if (internalLink != null && numberEnd + INTERNAL_LINK_END.length() == internalLink.end()) {
      return internalLink.end();
    }
    if (externalLink != null && numberEnd + 1 == externalLink.end()) {
      return externalLink.end();
    }
    if (text.startsWith(INTERNAL_LINK_BEGIN, begin)
        && text.startsWith(INTERNAL_LINK_END, numberEnd)) {
      return numberEnd + INTERNAL_LINK_END.length();
    }
    return numberEnd;
  }
}
