package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;

public final class NextCharacterFinder {

  private static final int NOT_SEARCHED = -1;

  private final String text;
  private final String characters;
  private final int[] nextPositions;

  public NextCharacterFinder(final String text, final String characters) {
    this.text = text;
    this.characters = characters;
    this.nextPositions = new int[characters.length()];
    Arrays.fill(nextPositions, NOT_SEARCHED);
  }

  public int next(final int from) {
    int next = text.length();
    for (int character = 0; character < nextPositions.length; character++) {
      if (nextPositions[character] < from) {
        nextPositions[character] = findNext(characters.charAt(character), from);
      }
      next = Math.min(next, nextPositions[character]);
    }
    return next;
  }

  private int findNext(final char character, final int from) {
    final int position = text.indexOf(character, from);
    return position < 0 ? text.length() : position;
  }
}
