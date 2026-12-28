package org.wpcleaner.api.analysis.template;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;

public record TemplateParameter(int begin, int end, @Nullable String name, String value)
    implements Element {

  public int valueBegin() {
    return end - value.length();
  }
}
