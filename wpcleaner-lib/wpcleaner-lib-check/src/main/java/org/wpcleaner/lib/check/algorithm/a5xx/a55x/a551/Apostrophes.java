package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a551;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.wpcleaner.lib.check.algorithm.tag.ApostropheFormatting;

final class Apostrophes {

  private static final Pattern FORMATTING = Pattern.compile(ApostropheFormatting.REGEX);
  private static final int ITALIC_LENGTH = 2;
  private static final int BOLD_LENGTH = 3;
  private static final int BOLD_ITALIC_LENGTH = ITALIC_LENGTH + BOLD_LENGTH;

  private Apostrophes() {}

  static boolean areBalanced(final String text) {
    final List<Integer> lengths =
        FORMATTING.matcher(text).results().map(MatchResult::group).map(String::length).toList();
    return isEven(lengths, ITALIC_LENGTH) && isEven(lengths, BOLD_LENGTH);
  }

  private static boolean isEven(final List<Integer> lengths, final int formattingLength) {
    return lengths.stream()
                .filter(length -> length == formattingLength || length == BOLD_ITALIC_LENGTH)
                .count()
            % 2
        == 0;
  }
}
