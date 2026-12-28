package org.wpcleaner.api.analysis.internallink;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.OptionalInt;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;

public record InternalLinkElement(
    int begin,
    int end,
    String target,
    @Nullable PageTitle title,
    @Nullable String anchor,
    @Nullable String text,
    boolean leadingColon)
    implements Element {

  private static final char ANCHOR = '#';
  private static final String LINK_END = "]]";

  public String displayedText() {
    return text != null ? text : fullTarget();
  }

  public String fullTarget() {
    return anchor == null ? target : target + ANCHOR + anchor;
  }

  public int textEnd() {
    return end - LINK_END.length();
  }

  public OptionalInt textBegin() {
    return text == null ? OptionalInt.empty() : OptionalInt.of(textEnd() - text.length());
  }
}
