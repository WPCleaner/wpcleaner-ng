package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.tag.TagElement;

record TagArea(TagElement tag, int begin, int end, boolean automatic, AloneAction aloneAction) {

  static TagArea of(
      final TagElement tag, final int begin, final int end, final AloneAction aloneAction) {
    return new TagArea(tag, begin, end, true, aloneAction);
  }

  TagArea withAutomatic(final boolean newAutomatic) {
    return new TagArea(tag, begin, end, newAutomatic, aloneAction);
  }
}
