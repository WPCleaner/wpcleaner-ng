package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnValues;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.NumberPrefix;

final class IsbnCorrections {

  private static final String DASHES = "‐\u2011–.";
  private static final char DASH = '-';
  private static final char TAB = '\t';
  private static final char SPACE = ' ';
  private static final char LOWER_CASE_X = 'x';
  private static final char UPPER_CASE_X = 'X';

  private final String text;
  private final List<SuggestedIdentifierTemplate> suggestedTemplates;

  IsbnCorrections(final String text, final List<SuggestedIdentifierTemplate> suggestedTemplates) {
    this.text = text;
    this.suggestedTemplates = List.copyOf(suggestedTemplates);
  }

  List<String> of(final IsbnElement isbn) {
    final TemplateElement template = isbn.template();
    if (template != null && isbn.begin() < template.begin()) {
      return List.of(text.substring(template.begin(), isbn.end()));
    }
    final List<String> corrections = new ArrayList<>();
    final String cleanedValue = cleanValue(isbn.value());
    for (final NumberPrefix numberPrefix : NumberPrefix.ALL) {
      if (numberPrefix.prefixes(isbn.number())) {
        final int numberBegin = findNumberBegin(cleanedValue, numberPrefix.prefix());
        if (numberBegin >= 0) {
          add(corrections, isbn, cleanedValue.substring(numberBegin));
        }
      }
    }
    add(corrections, isbn, cleanedValue);
    final String substitutedValue =
        cleanedValue.replace('x', 'X').replace('O', '0').replace('I', '1').replace('B', '8');
    if (IsbnValues.hasOnlyIsbnCharacters(substitutedValue)) {
      add(corrections, isbn, substitutedValue);
    }
    return List.copyOf(corrections);
  }

  private static String cleanValue(final String value) {
    final StringBuilder cleanedValue = new StringBuilder();
    for (int index = 0; index < value.length(); index++) {
      final char character = value.charAt(index);
      if (IsbnElement.POSSIBLE_CHARACTERS.indexOf(character) >= 0
          || IsbnElement.EXTRA_CHARACTERS.indexOf(character) >= 0) {
        cleanedValue.append(character);
      } else if (DASHES.indexOf(character) >= 0) {
        cleanedValue.append(DASH);
      } else if (character == TAB) {
        cleanedValue.append(SPACE);
      } else if (character == LOWER_CASE_X) {
        cleanedValue.append(UPPER_CASE_X);
      } else {
        cleanedValue.append(character);
      }
    }
    return cleanedValue.toString().trim();
  }

  private static int findNumberBegin(final String value, final String numberPrefix) {
    int index = 0;
    for (int prefixIndex = 0; prefixIndex < numberPrefix.length(); prefixIndex++) {
      index = skipSeparators(value, index);
      if (index >= value.length() || value.charAt(index) != numberPrefix.charAt(prefixIndex)) {
        return -1;
      }
      index++;
    }
    while (index < value.length()
        && !Character.isDigit(value.charAt(index))
        && value.charAt(index) != UPPER_CASE_X) {
      index++;
    }
    return index < value.length() ? index : -1;
  }

  private static int skipSeparators(final String value, final int begin) {
    int index = begin;
    while (index < value.length()
        && (Character.isWhitespace(value.charAt(index)) || value.charAt(index) == DASH)) {
      index++;
    }
    return index;
  }

  private void add(final List<String> corrections, final IsbnElement isbn, final String value) {
    if (isbn.isTemplateParameter()) {
      addDistinct(corrections, value);
      return;
    }
    addDistinct(corrections, IsbnValues.PREFIX_WITH_SPACE + value);
    for (final SuggestedIdentifierTemplate suggestedTemplate : suggestedTemplates) {
      addDistinct(corrections, suggestedTemplate.build(value));
    }
  }

  private static void addDistinct(final List<String> corrections, final String correction) {
    if (!corrections.contains(correction)) {
      corrections.add(correction);
    }
  }
}
