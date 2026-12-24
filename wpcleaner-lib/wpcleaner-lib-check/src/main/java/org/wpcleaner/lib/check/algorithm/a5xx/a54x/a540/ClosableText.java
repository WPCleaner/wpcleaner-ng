package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.regex.Pattern;

final class ClosableText {

  private static final Pattern CLEAN =
      Pattern.compile("(?:[\\p{L}\\p{M}\\p{N}\\s]|(?<=\\p{L})['’-](?=\\p{L}))*[,.!?:;…]?");
  private static final Pattern DIGIT = Pattern.compile("\\p{N}");
  private static final Pattern LETTER = Pattern.compile("\\p{L}");

  private ClosableText() {}

  static boolean isClean(final String text) {
    return CLEAN.matcher(text).matches()
        && !(DIGIT.matcher(text).find() && LETTER.matcher(text).find());
  }
}
