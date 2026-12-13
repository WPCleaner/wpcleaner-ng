package org.wpcleaner.lib.check.algorithm.identifier.issn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateKind;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierValues;

final class IssnTemplateScanner {

  private static final String WIKIDATA_VALUE = "{{#property:p236}}";
  private static final String SPACE_CHARACTERS = " \n";
  private static final char COMMENT_START = '<';

  private final PageAnalysis analysis;
  private final String text;
  private final List<IssnFormattingTemplate> autoDashTemplates;
  private final List<IssnFormattingTemplate> autoFormatTemplates;

  IssnTemplateScanner(
      final PageAnalysis analysis,
      final List<IssnFormattingTemplate> autoDashTemplates,
      final List<IssnFormattingTemplate> autoFormatTemplates) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.autoDashTemplates = List.copyOf(autoDashTemplates);
    this.autoFormatTemplates = List.copyOf(autoFormatTemplates);
  }

  Optional<IssnElement> scanValue(
      final TemplateElement template,
      final IdentifierTemplateParameter parameter,
      final IdentifierTemplateKind kind) {
    final String trimmedValue = parameter.parameter().value().trim();
    if (trimmedValue.isEmpty() || WIKIDATA_VALUE.equalsIgnoreCase(trimmedValue)) {
      return Optional.empty();
    }
    final int valueBegin = parameter.valueBegin(text);
    final int valueEnd = valueBegin + trimmedValue.length();
    final boolean autoFormat =
        IssnFormattingTemplate.matches(autoFormatTemplates, template, parameter.name());
    final boolean autoDash =
        autoFormat || IssnFormattingTemplate.matches(autoDashTemplates, template, parameter.name());
    final ValueScan scan = new ValueScan(autoDash, autoFormat);
    int index = valueBegin;
    while (scan.ok && index < valueEnd) {
      index = scan.scanAt(index);
    }
    if (scan.ok && scan.numberBegin >= 0) {
      return Optional.of(
          new IssnElement(
              scan.numberBegin,
              scan.numberEnd,
              text.substring(scan.numberBegin, scan.numberEnd),
              IdentifierValues.cleanNumber(
                  analysis, scan.numberBegin, scan.numberEnd, IssnElement.POSSIBLE_CHARACTERS),
              true,
              scan.isCorrect(),
              kind.isHelpRequested(),
              template));
    }
    if (kind.isHelpRequested() || scan.empty) {
      return Optional.empty();
    }
    return Optional.of(
        new IssnElement(
            valueBegin,
            valueEnd,
            text.substring(valueBegin, valueEnd),
            IdentifierValues.cleanNumber(
                analysis, valueBegin, valueEnd, IssnElement.POSSIBLE_CHARACTERS),
            true,
            false,
            false,
            template));
  }

  private final class ValueScan {

    private final boolean autoDash;
    private final boolean autoFormat;
    private boolean ok = true;
    private boolean correct = true;
    private boolean empty = true;
    private boolean hasSeparator;
    private boolean hasExtraSeparator;
    private boolean hasExtraCharacters;
    private int characterCount;
    private int numberBegin = -1;
    private int numberEnd = -1;

    private ValueScan(final boolean autoDash, final boolean autoFormat) {
      this.autoDash = autoDash;
      this.autoFormat = autoFormat;
    }

    private int scanAt(final int index) {
      final char character = normalizeDash(text.charAt(index));
      if (character == COMMENT_START) {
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
      empty = false;
      if (SPACE_CHARACTERS.indexOf(character) >= 0) {
        hasExtraCharacters |= numberBegin >= 0;
      } else if (IssnElement.POSSIBLE_CHARACTERS.indexOf(character) >= 0) {
        scanPossibleCharacter(index, character);
      } else if (character == IssnElement.SEPARATOR) {
        if (characterCount == IssnElement.ISSN_LENGTH / 2 && !hasSeparator) {
          hasSeparator = true;
        } else {
          hasExtraSeparator = true;
        }
      } else if (IssnElement.INCORRECT_CHARACTERS.indexOf(character) >= 0) {
        correct = false;
      } else {
        ok = false;
        return index;
      }
      return index + 1;
    }

    private char normalizeDash(final char character) {
      return autoDash && IssnElement.OTHER_DASHES.indexOf(character) >= 0
          ? IssnElement.SEPARATOR
          : character;
    }

    private void scanPossibleCharacter(final int index, final char character) {
      if (hasExtraCharacters && !autoFormat) {
        correct = false;
      }
      characterCount++;
      numberEnd = index + 1;
      if (Character.isDigit(character)) {
        if (numberBegin < 0) {
          numberBegin = index;
        }
      } else if (characterCount != IssnElement.ISSN_LENGTH) {
        correct = false;
      }
    }

    private boolean isCorrect() {
      if (characterCount != IssnElement.ISSN_LENGTH) {
        return correct;
      }
      return correct && (hasSeparator || autoDash) && (!hasExtraSeparator || autoFormat);
    }
  }
}
