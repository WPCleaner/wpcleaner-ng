package org.wpcleaner.api.analysis.interwikilink;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.OptionalInt;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;

public record InterwikiLinkElement(
    int begin,
    int end,
    String prefix,
    String target,
    @Nullable String anchor,
    @Nullable String text,
    boolean leadingColon)
    implements Element {

  private static final String LINK_END = "]]";

  public int textEnd() {
    return end - LINK_END.length();
  }

  public OptionalInt textBegin() {
    return text == null ? OptionalInt.empty() : OptionalInt.of(textEnd() - text.length());
  }
}
