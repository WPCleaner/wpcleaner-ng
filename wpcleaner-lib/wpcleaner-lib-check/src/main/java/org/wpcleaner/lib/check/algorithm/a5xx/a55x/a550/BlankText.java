package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a550;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.regex.Pattern;
import org.wpcleaner.lib.check.algorithm.tag.ApostropheFormatting;
import org.wpcleaner.lib.check.algorithm.tag.NowikiTags;

final class BlankText {

  private static final String SPACE = "[ \\u00A0]|&nbsp;";
  private static final Pattern BLANK_TEXT =
      Pattern.compile(
          "(?:" + SPACE + "|" + NowikiTags.REGEX + "|" + ApostropheFormatting.REGEX + ")++");
  private static final List<String> SPACES = List.of(" ", "\u00A0", "&nbsp;");

  private BlankText() {}

  static boolean isBlank(final String text) {
    return BLANK_TEXT.matcher(text).matches();
  }

  static boolean hasSpace(final String text) {
    final String content = NowikiTags.remove(text);
    return SPACES.stream().anyMatch(content::contains);
  }
}
