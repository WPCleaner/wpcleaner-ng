package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a555;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;

record Nowiki(ClosedTagElement tag, String content) {

  private static final String PUNCTUATION_INSIDE = ".,()";
  private static final String PUNCTUATION_OUTSIDE_ONLY = ";:*/";
  private static final char APOSTROPHE = '\'';

  static Nowiki of(final String text, final ClosedTagElement tag) {
    final String content =
        tag.element() instanceof CompleteTagElement pair
            ? text.substring(pair.startTag().end(), pair.endTag().begin())
            : "";
    return new Nowiki(tag, content);
  }

  boolean isSelfClosing() {
    return !(tag.element() instanceof CompleteTagElement);
  }

  boolean isInPlainText(final String text) {
    return content.chars().allMatch(Nowiki::isPlainInside) && isSurroundedByPlainText(text);
  }

  private boolean isSurroundedByPlainText(final String text) {
    final boolean hasBefore = tag.begin() > 0;
    final boolean hasAfter = tag.end() < text.length();
    final boolean apostropheBefore = hasBefore && text.charAt(tag.begin() - 1) == APOSTROPHE;
    final boolean apostropheAfter = hasAfter && text.charAt(tag.end()) == APOSTROPHE;
    return !(apostropheBefore && apostropheAfter)
        && (!hasBefore || apostropheBefore || isPlainOutside(text.charAt(tag.begin() - 1)))
        && (!hasAfter || apostropheAfter || isPlainOutside(text.charAt(tag.end())));
  }

  private static boolean isPlainOutside(final int character) {
    return isPlainInside(character) || PUNCTUATION_OUTSIDE_ONLY.indexOf(character) >= 0;
  }

  private static boolean isPlainInside(final int character) {
    return Character.isAlphabetic(character)
        || Character.isDigit(character)
        || Character.isWhitespace(character)
        || Character.isSpaceChar(character)
        || PUNCTUATION_INSIDE.indexOf(character) >= 0;
  }
}
