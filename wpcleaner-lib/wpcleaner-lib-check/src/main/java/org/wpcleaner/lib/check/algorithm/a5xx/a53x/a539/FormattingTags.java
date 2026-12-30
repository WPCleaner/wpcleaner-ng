package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Set;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;

final class FormattingTags {

  private static final Set<HtmlTagType> TYPES =
      Set.of(
          HtmlTagType.B,
          HtmlTagType.BIG,
          HtmlTagType.CODE,
          HtmlTagType.EM,
          HtmlTagType.FONT,
          HtmlTagType.I,
          HtmlTagType.S,
          HtmlTagType.SMALL,
          HtmlTagType.STRIKE,
          HtmlTagType.STRONG,
          HtmlTagType.TT,
          HtmlTagType.U);

  private FormattingTags() {}

  static boolean contains(final TagElement tag) {
    return tag.type().filter(TYPES::contains).isPresent();
  }
}
