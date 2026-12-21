package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;

record OptionSuggestion(
    String initialText, @Nullable String targetMagicWord, String targetText, boolean automatic) {

  static OptionSuggestion removal(final String initialText, final boolean automatic) {
    return new OptionSuggestion(initialText, null, "", automatic);
  }

  boolean isRemoval() {
    return targetText.isEmpty();
  }
}
