package org.wpcleaner.lib.check.algorithm.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.regex.Pattern;

public final class NowikiTags {

  public static final String REGEX = "(?i:</?nowiki\\s*/?>)";

  private static final Pattern NOWIKI_TAG = Pattern.compile(REGEX);

  private NowikiTags() {}

  public static String remove(final String text) {
    return NOWIKI_TAG.matcher(text).replaceAll("");
  }
}
