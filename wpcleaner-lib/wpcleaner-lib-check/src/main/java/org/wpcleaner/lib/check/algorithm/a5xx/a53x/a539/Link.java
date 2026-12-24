package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;

record Link(int begin, int end, int textBegin, int textEnd) implements Element {

  static Link of(final Element link, final @Nullable String text, final int closingLength) {
    final int textEnd = link.end() - closingLength;
    final int textBegin = text == null ? link.begin() : textEnd - text.length();
    return new Link(link.begin(), link.end(), textBegin, textEnd);
  }

  boolean isCrossedBy(final Element element) {
    return startsInside(element) || endsInside(element);
  }

  private boolean startsInside(final Element element) {
    return element.begin() > begin && element.begin() < end && element.end() > end;
  }

  private boolean endsInside(final Element element) {
    return element.begin() < begin && element.end() > begin && element.end() < end;
  }
}
