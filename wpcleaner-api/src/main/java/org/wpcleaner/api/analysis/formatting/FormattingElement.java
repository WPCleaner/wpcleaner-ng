package org.wpcleaner.api.analysis.formatting;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;

public record FormattingElement(
    FormattingType type, FormattingMarkup opening, @Nullable FormattingMarkup closing, int end)
    implements Element {

  @Override
  public int begin() {
    return opening.begin();
  }
}
