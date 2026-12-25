package org.wpcleaner.api.analysis.externallink;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.OptionalInt;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;

public record ExternalLinkElement(
    int begin, int end, String target, @Nullable String text, boolean bracketed)
    implements Element {

  private static final int LINK_END_LENGTH = 1;

  public int textEnd() {
    return bracketed ? end - LINK_END_LENGTH : end;
  }

  public OptionalInt textBegin() {
    return text == null ? OptionalInt.empty() : OptionalInt.of(textEnd() - text.length());
  }
}
