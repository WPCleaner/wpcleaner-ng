package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;

record ContentPart(int begin, int end, Kind kind) implements Element {

  enum Kind {
    BLOCK,
    INLINE,
    INVISIBLE
  }

  static ContentPart of(final Element element, final Kind kind) {
    return new ContentPart(element.begin(), element.end(), kind);
  }

  boolean is(final Kind other) {
    return kind == other;
  }
}
