package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateKind;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;

final class PmidTemplateScanner {

  private static final String TRAILING_SPACES = " \n";

  private final PageAnalysis analysis;
  private final String text;

  PmidTemplateScanner(final PageAnalysis analysis) {
    this.analysis = analysis;
    this.text = analysis.getText();
  }

  Optional<PmidElement> scanValue(
      final TemplateElement template,
      final IdentifierTemplateParameter parameter,
      final IdentifierTemplateKind kind) {
    if (parameter.parameter().value().isBlank()) {
      return Optional.empty();
    }
    final int valueBegin = parameter.valueBegin(text);
    final int valueEnd = valueBegin + parameter.parameter().value().trim().length();
    final ValueScan scan = new ValueScan();
    int index = valueBegin;
    while (scan.ok && index < valueEnd) {
      index = scan.scanAt(index);
    }
    if (scan.ok && scan.numberBegin >= 0) {
      return Optional.of(
          new PmidElement(
              scan.numberBegin,
              scan.numberEnd,
              text.substring(scan.numberBegin, scan.numberEnd),
              true,
              scan.correct,
              template));
    }
    if (kind != IdentifierTemplateKind.IDENTIFIER_PARAMETER || scan.empty) {
      return Optional.empty();
    }
    return Optional.of(
        new PmidElement(
            valueBegin, valueEnd, text.substring(valueBegin, valueEnd), true, false, template));
  }

  private final class ValueScan {

    private boolean ok = true;
    private boolean correct = true;
    private boolean empty = true;
    private boolean spaceAfterNumber;
    private int numberBegin = -1;
    private int numberEnd = -1;

    private int scanAt(final int index) {
      final char character = text.charAt(index);
      if (PmidElement.isDigit(character)) {
        empty = false;
        if (numberBegin < 0) {
          numberBegin = index;
        }
        correct &= !spaceAfterNumber;
        numberEnd = index + 1;
        return index + 1;
      }
      if (numberBegin >= 0 && TRAILING_SPACES.indexOf(character) >= 0) {
        spaceAfterNumber = true;
        return index + 1;
      }
      if (PmidElement.INCORRECT_CHARACTERS.indexOf(character) >= 0) {
        empty &= Character.isWhitespace(character);
        correct = false;
        return index + 1;
      }
      final Optional<Integer> commentEnd =
          analysis.getComments().stream()
              .filter(comment -> comment.begin() == index)
              .map(Element::end)
              .findFirst();
      if (commentEnd.isPresent()) {
        return commentEnd.get();
      }
      empty = false;
      ok = false;
      return index;
    }
  }
}
