package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

record IsbnNumber(int numberBegin, int numberEnd, int end, boolean correct) {

  static IsbnNumber scan(final String text, final int begin, final boolean correctBefore) {
    final int numberBegin = skipSeparators(text, begin);
    final boolean correctBegin = correctBefore && numberBegin == begin;
    int index = numberBegin;
    int numberEnd = numberBegin;
    boolean correct = correctBegin;
    boolean nextCorrect = correctBegin;
    while (index < text.length() && isNumberCharacter(text.charAt(index))) {
      final char character = text.charAt(index);
      if (isPossibleCharacter(character)) {
        numberEnd = index + 1;
        correct = nextCorrect;
      } else if (isIncorrectCharacter(character)) {
        nextCorrect = false;
      }
      index++;
    }
    final boolean followedByLetter =
        index < text.length() && numberEnd == index && Character.isLetter(text.charAt(index));
    return new IsbnNumber(numberBegin, numberEnd, index, correct && !followedByLetter);
  }

  private static int skipSeparators(final String text, final int begin) {
    int index = begin;
    while (index < text.length()
        && (IsbnElement.EXTRA_CHARACTERS.indexOf(text.charAt(index)) >= 0
            || isIncorrectCharacter(text.charAt(index)))) {
      index++;
    }
    return index;
  }

  private static boolean isNumberCharacter(final char character) {
    return isPossibleCharacter(character)
        || IsbnElement.EXTRA_CHARACTERS.indexOf(character) >= 0
        || isIncorrectCharacter(character);
  }

  private static boolean isPossibleCharacter(final char character) {
    return IsbnElement.POSSIBLE_CHARACTERS.indexOf(character) >= 0;
  }

  private static boolean isIncorrectCharacter(final char character) {
    return IsbnElement.INCORRECT_CHARACTERS.indexOf(character) >= 0;
  }

  boolean isEmpty() {
    return numberEnd <= numberBegin;
  }
}
