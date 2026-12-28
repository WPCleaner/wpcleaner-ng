package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a548;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.Optional;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

record TrailingPunctuation(String text) {

  private static final String REPORTED_AT_END = ",;(";
  private static final String REPORTED_ALONE = ".:)";
  private static final char SEMICOLON = ';';
  private static final String CHARACTER_REFERENCE_STARTS = "&#";

  static Optional<TrailingPunctuation> find(final String label) {
    final int position = SkippedCharacters.WHITESPACE.backward(label, label.length()) - 1;
    if (position < 0) {
      return Optional.empty();
    }
    final char punctuation = label.charAt(position);
    final int contentEnd = SkippedCharacters.WHITESPACE.backward(label, position);
    final boolean reported =
        REPORTED_AT_END.indexOf(punctuation) >= 0
            ? punctuation != SEMICOLON || !endsCharacterReference(label, position)
            : contentEnd == 0 && REPORTED_ALONE.indexOf(punctuation) >= 0;
    return reported
        ? Optional.of(new TrailingPunctuation(label.substring(contentEnd)))
        : Optional.empty();
  }

  private static boolean endsCharacterReference(final String label, final int semicolon) {
    int index = semicolon - 1;
    while (index > 0 && Character.isLetterOrDigit(label.charAt(index))) {
      index--;
    }
    return index >= 0 && CHARACTER_REFERENCE_STARTS.indexOf(label.charAt(index)) >= 0;
  }

  boolean isWholeLabel(final String label) {
    return text.length() == label.length();
  }

  boolean isSingleCharacter() {
    return text.length() == 1;
  }
}
