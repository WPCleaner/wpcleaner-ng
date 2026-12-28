package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a549;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.regex.Pattern;

record LinkText(String text, boolean nowiki, boolean punctuation, boolean otherContent) {

  private static final Pattern NOWIKI_TAG =
      Pattern.compile("</?nowiki\\s*/?>", Pattern.CASE_INSENSITIVE);
  private static final String PUNCTUATION = ".,;:()";
  private static final List<Character> SPACES = List.of(' ', '\u00A0');

  static LinkText of(final String text) {
    final String content = NOWIKI_TAG.matcher(text).replaceAll("");
    return new LinkText(
        text,
        content.length() != text.length(),
        content.chars().anyMatch(LinkText::isPunctuation),
        content.chars().anyMatch(c -> !isPunctuation(c) && !SPACES.contains((char) c)));
  }

  private static boolean isPunctuation(final int character) {
    return PUNCTUATION.indexOf(character) >= 0;
  }

  boolean isOnlyNowiki() {
    return nowiki && !punctuation && !otherContent;
  }

  boolean isOnlyPunctuation() {
    return punctuation && !otherContent;
  }
}
