package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;

record Area(int begin, int end, int contentBegin, int contentEnd, boolean block)
    implements Element {

  boolean contains(final Element element) {
    return element.begin() >= begin && element.end() <= end;
  }
}
