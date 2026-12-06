package org.wpcleaner.lib.check.algorithm.identifier.issn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierValues;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

final class IssnTemplateScanner {

  private static final String ISSN_PARAMETER = "issn";
  private static final String WIKIDATA_VALUE = "{{#property:p236}}";
  private static final String SPACE_CHARACTERS = " \n";
  private static final char COMMENT_START = '<';

  private final PageAnalysis analysis;
  private final String text;
  private final List<IgnoredIdentifierTemplate> ignoredTemplates;
  private final List<IssnFormattingTemplate> autoDashTemplates;
  private final List<IssnFormattingTemplate> autoFormatTemplates;

  IssnTemplateScanner(
      final PageAnalysis analysis,
      final List<IgnoredIdentifierTemplate> ignoredTemplates,
      final List<IssnFormattingTemplate> autoDashTemplates,
      final List<IssnFormattingTemplate> autoFormatTemplates) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.ignoredTemplates = List.copyOf(ignoredTemplates);
    this.autoDashTemplates = List.copyOf(autoDashTemplates);
    this.autoFormatTemplates = List.copyOf(autoFormatTemplates);
  }

  List<IssnElement> scanIssnTemplate(final TemplateElement template, final String name) {
    return scan(template, name::equals, true, false);
  }

  List<IssnElement> scanHelpNeededTemplate(final TemplateElement template, final String name) {
    return scan(template, name::equals, false, true);
  }

  List<IssnElement> scanIssnParameters(final TemplateElement template) {
    return scan(template, IssnTemplateScanner::isIssnParameterName, true, false);
  }

  private static boolean isIssnParameterName(final String name) {
    final String lowerCaseName = name.toLowerCase(Locale.ROOT);
    return lowerCaseName.startsWith(ISSN_PARAMETER)
        && lowerCaseName.substring(ISSN_PARAMETER.length()).chars().allMatch(Character::isDigit);
  }

  private List<IssnElement> scan(
      final TemplateElement template,
      final Predicate<String> nameMatcher,
      final boolean acceptAllValues,
      final boolean helpRequested) {
    if (ignoredTemplates.stream().anyMatch(ignored -> ignored.ignoresTemplate(template))) {
      return List.of();
    }
    final List<IssnElement> issns = new ArrayList<>();
    for (final IdentifierTemplateParameter parameter : IdentifierTemplateParameter.of(template)) {
      final String value = parameter.parameter().value().trim();
      if (nameMatcher.test(parameter.name())
          && !value.isEmpty()
          && !WIKIDATA_VALUE.equalsIgnoreCase(value)) {
        scanValue(template, parameter, acceptAllValues, helpRequested).ifPresent(issns::add);
      }
    }
    return List.copyOf(issns);
  }

  private Optional<IssnElement> scanValue(
      final TemplateElement template,
      final IdentifierTemplateParameter parameter,
      final boolean acceptAllValues,
      final boolean helpRequested) {
    final int valueBegin = parameter.valueBegin(text);
    final int valueEnd = valueBegin + parameter.parameter().value().trim().length();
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
              helpRequested,
              template));
    }
    if (!acceptAllValues || scan.empty) {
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
