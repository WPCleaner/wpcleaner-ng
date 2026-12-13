package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextNumber;

final class PmidTextNumber {

  private PmidTextNumber() {}

  static IdentifierTextNumber scan(
      final String text, final int begin, final boolean correctBefore) {
    int numberBegin = -1;
    int numberEnd = -1;
    boolean correct = correctBefore;
    boolean nextCorrect = correctBefore;
    int index = begin;
    while (index < text.length()) {
      final char character = text.charAt(index);
      if (PmidElement.isDigit(character)) {
        if (numberBegin < 0) {
          numberBegin = index;
        }
        numberEnd = index + 1;
        correct = nextCorrect;
      } else if (PmidElement.INCORRECT_CHARACTERS.indexOf(character) >= 0) {
        nextCorrect = false;
      } else {
        break;
      }
      index++;
    }
    if (numberEnd == index && index < text.length() && Character.isLetter(text.charAt(index))) {
      correct = false;
    }
    return new IdentifierTextNumber(numberBegin, numberEnd, index, correct);
  }
}
