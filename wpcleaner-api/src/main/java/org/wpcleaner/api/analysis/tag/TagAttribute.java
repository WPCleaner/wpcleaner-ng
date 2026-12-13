package org.wpcleaner.api.analysis.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;

public record TagAttribute(int begin, int end, String name, @Nullable String value, int valueBegin)
    implements Element {

  public int valueEnd() {
    return value == null ? valueBegin : valueBegin + value.length();
  }
}
