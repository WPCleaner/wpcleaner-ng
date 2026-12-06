package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierValues;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

final class IsbnTemplateScanner {

  private static final String ISBN_PARAMETER = "isbn";
  private static final Set<String> WIKIDATA_VALUES =
      Set.of("{{#property:p212}}", "{{#property:p957}}");
  private static final List<String> NUMBER_PREFIXES = List.of("10", "13");
  private static final String TEXT_PREFIX = "ISBN";
  private static final char TEXT_PREFIX_END = ':';

  private final PageAnalysis analysis;
  private final List<IgnoredIdentifierTemplate> ignoredTemplates;

  IsbnTemplateScanner(
      final PageAnalysis analysis, final List<IgnoredIdentifierTemplate> ignoredTemplates) {
    this.analysis = analysis;
    this.ignoredTemplates = List.copyOf(ignoredTemplates);
  }

  List<IsbnElement> scanIsbnTemplate(final TemplateElement template, final String name) {
    return scan(template, name::equals, true, false);
  }

  List<IsbnElement> scanHelpNeededTemplate(final TemplateElement template, final String name) {
    return scan(template, name::equals, false, true);
  }

  List<IsbnElement> scanIsbnParameters(final TemplateElement template) {
    return scan(template, IsbnTemplateScanner::isIsbnParameterName, true, false);
  }

  private static boolean isIsbnParameterName(final String name) {
    final String lowerCaseName = name.toLowerCase(Locale.ROOT);
    return lowerCaseName.startsWith(ISBN_PARAMETER)
        && lowerCaseName.substring(ISBN_PARAMETER.length()).chars().allMatch(Character::isDigit);
  }

  private List<IsbnElement> scan(
      final TemplateElement template,
      final Predicate<String> nameMatcher,
      final boolean acceptAllValues,
      final boolean helpRequested) {
    if (ignoredTemplates.stream().anyMatch(ignored -> ignored.ignoresTemplate(template))) {
      return List.of();
    }
    final List<IsbnElement> isbns = new ArrayList<>();
    for (final IdentifierTemplateParameter parameter : IdentifierTemplateParameter.of(template)) {
      if (nameMatcher.test(parameter.name())
          && hasIsbnValue(parameter)
          && ignoredTemplates.stream()
              .noneMatch(ignored -> ignored.ignoresParameter(template, parameter.name()))) {
        scanValue(template, parameter, acceptAllValues, helpRequested).ifPresent(isbns::add);
      }
    }
    return List.copyOf(isbns);
  }

  private static boolean hasIsbnValue(final IdentifierTemplateParameter parameter) {
    final String value = parameter.parameter().value().trim();
    return !WIKIDATA_VALUES.contains(value.toLowerCase(Locale.ROOT));
  }

  private Optional<IsbnElement> scanValue(
      final TemplateElement template,
      final IdentifierTemplateParameter parameter,
      final boolean acceptAllValues,
      final boolean helpRequested) {
    final String text = analysis.getText();
    final int valueBegin = parameter.valueBegin(text);
    final int valueEnd = skipWhitespaceBackward(text, valueBegin, parameter.parameter().end());
    final String strippedValue = stripComments(valueBegin, valueEnd).trim();
    if (strippedValue.isEmpty()) {
      return Optional.empty();
    }
    final String number =
        IdentifierValues.cleanNumber(
            analysis, valueBegin, valueEnd, IsbnElement.POSSIBLE_CHARACTERS);
    if (strippedValue.chars().anyMatch(IsbnTemplateScanner::isUnexpectedCharacter)) {
      if (!acceptAllValues) {
        return Optional.empty();
      }
      return Optional.of(
          new IsbnElement(
              valueBegin,
              valueBegin + strippedValue.length(),
              strippedValue,
              number,
              true,
              false,
              false,
              template));
    }
    final String value = text.substring(valueBegin, valueEnd);
    if (strippedValue.chars().anyMatch(IsbnTemplateScanner::isIncorrectCharacter)) {
      return Optional.of(
          new IsbnElement(
              valueBegin, valueEnd, value, number, true, false, helpRequested, template));
    }
    return Optional.of(
        findNumberPrefixBegin(template)
            .or(() -> findTextPrefixBegin(template))
            .map(
                prefixBegin ->
                    new IsbnElement(
                        prefixBegin,
                        template.end(),
                        value,
                        number,
                        true,
                        false,
                        helpRequested,
                        template))
            .orElseGet(
                () ->
                    new IsbnElement(
                        valueBegin, valueEnd, value, number, true, true, helpRequested, template)));
  }

  private static int skipWhitespaceBackward(final String text, final int begin, final int end) {
    int index = end;
    while (index > begin && Character.isWhitespace(text.charAt(index - 1))) {
      index--;
    }
    return index;
  }

  private static boolean isUnexpectedCharacter(final int character) {
    return IsbnElement.POSSIBLE_CHARACTERS.indexOf(character) < 0
        && IsbnElement.EXTRA_CHARACTERS.indexOf(character) < 0
        && !isIncorrectCharacter(character);
  }

  private static boolean isIncorrectCharacter(final int character) {
    return IsbnElement.INCORRECT_CHARACTERS.indexOf(character) >= 0;
  }

  private String stripComments(final int begin, final int end) {
    final String text = analysis.getText();
    final StringBuilder strippedValue = new StringBuilder();
    int index = begin;
    while (index < end) {
      final int currentIndex = index;
      final Optional<Integer> commentEnd =
          analysis.getComments().stream()
              .filter(comment -> comment.begin() == currentIndex)
              .map(Element::end)
              .findFirst();
      if (commentEnd.isPresent()) {
        index = commentEnd.get();
      } else {
        strippedValue.append(text.charAt(index));
        index++;
      }
    }
    return strippedValue.toString();
  }

  private Optional<Integer> findNumberPrefixBegin(final TemplateElement template) {
    final String text = analysis.getText();
    int index = skipSpacesBackward(text, template.begin());
    if (index == 0 || text.charAt(index - 1) != '-') {
      return Optional.empty();
    }
    index = skipSpacesBackward(text, index - 1);
    final int prefixBegin = index - 2;
    if (prefixBegin < 0) {
      return Optional.empty();
    }
    final boolean isNumberPrefix =
        NUMBER_PREFIXES.stream().anyMatch(prefix -> text.startsWith(prefix, prefixBegin));
    if (!isNumberPrefix || (prefixBegin > 0 && Character.isDigit(text.charAt(prefixBegin - 1)))) {
      return Optional.empty();
    }
    return Optional.of(prefixBegin);
  }

  private Optional<Integer> findTextPrefixBegin(final TemplateElement template) {
    final String text = analysis.getText();
    int index = skipSpacesBackward(text, template.begin());
    if (index > 0 && text.charAt(index - 1) == TEXT_PREFIX_END) {
      index = skipSpacesBackward(text, index - 1);
    }
    final int prefixBegin = index - TEXT_PREFIX.length();
    if (prefixBegin < 0
        || !text.startsWith(TEXT_PREFIX, prefixBegin)
        || (prefixBegin > 0 && Character.isLetterOrDigit(text.charAt(prefixBegin - 1)))) {
      return Optional.empty();
    }
    return Optional.of(prefixBegin);
  }

  private static int skipSpacesBackward(final String text, final int end) {
    int index = end;
    while (index > 0 && text.charAt(index - 1) == ' ') {
      index--;
    }
    return index;
  }
}
