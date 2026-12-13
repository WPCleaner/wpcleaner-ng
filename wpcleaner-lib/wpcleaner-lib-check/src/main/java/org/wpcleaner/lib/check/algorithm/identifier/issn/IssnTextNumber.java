package org.wpcleaner.lib.check.algorithm.identifier.issn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextNumber;

final class IssnTextNumber {

  private IssnTextNumber() {}

  static IdentifierTextNumber scan(
      final String text, final int begin, final boolean correctBefore) {
    final NumberScan scan = new NumberScan(correctBefore);
    int index = begin;
    while (index < text.length() && scan.accept(text.charAt(index), index)) {
      index++;
    }
    if (scan.numberEnd == index
        && index < text.length()
        && Character.isLetter(text.charAt(index))) {
      scan.correct = false;
    }
    return new IdentifierTextNumber(
        scan.numberBegin, scan.numberEnd, index, scan.correct && scan.hasSeparator);
  }

  private static final class NumberScan {

    private int numberBegin = -1;
    private int numberEnd = -1;
    private int characterCount;
    private boolean hasSeparator;
    private boolean correct;
    private boolean nextCorrect;

    private NumberScan(final boolean correctBefore) {
      this.correct = correctBefore;
      this.nextCorrect = correctBefore;
    }

    private boolean accept(final char character, final int index) {
      if (IssnElement.POSSIBLE_CHARACTERS.indexOf(character) >= 0) {
        acceptPossibleCharacter(index);
        return true;
      }
      if (character == IssnElement.SEPARATOR) {
        acceptSeparator();
        return true;
      }
      if (IssnElement.INCORRECT_CHARACTERS.indexOf(character) >= 0) {
        nextCorrect = false;
        return true;
      }
      return false;
    }

    private void acceptPossibleCharacter(final int index) {
      if (numberBegin < 0) {
        numberBegin = index;
      }
      numberEnd = index + 1;
      characterCount++;
      correct = nextCorrect;
    }

    private void acceptSeparator() {
      if (characterCount == IssnElement.ISSN_LENGTH / 2) {
        hasSeparator = true;
      } else {
        nextCorrect = false;
      }
    }
  }
}
