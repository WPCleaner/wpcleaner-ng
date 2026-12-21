package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.repository.magicword.MagicWord;

final class AliasMatcher {

  static final String PLACEHOLDER = "$1";
  private static final String SEPARATORS_AFTER_NAME = "=:-)(";
  private static final char NAME_SEPARATOR = '=';
  private static final Set<String> WIDTH_UNIT_MISTAKES = Set.of("p", "x", "px", "xp", "ppx");
  private static final String WIDTH_UNIT = "px";
  private static final int TWO = 2;
  private static final int THREE = 3;

  private final PageAnalysis analysis;

  AliasMatcher(final PageAnalysis analysis) {
    this.analysis = analysis;
  }

  Optional<OptionSuggestion> match(
      final String text, final boolean automatic, final boolean complex) {
    return ImageOptionKinds.SUGGESTED.stream()
        .map(analysis::getMagicWord)
        .flatMap(Optional::stream)
        .flatMap(
            magicWord ->
                magicWord.aliases().stream()
                    .map(alias -> matchAlias(magicWord, alias, text, automatic, complex))
                    .flatMap(Optional::stream))
        .findFirst();
  }

  private static Optional<OptionSuggestion> matchAlias(
      final MagicWord magicWord,
      final String alias,
      final String text,
      final boolean automatic,
      final boolean complex) {
    final int prefixLength = alias.indexOf(PLACEHOLDER);
    if (prefixLength < 0) {
      return alias.equalsIgnoreCase(text)
          ? Optional.of(new OptionSuggestion(text, magicWord.name(), alias, automatic))
          : Optional.empty();
    }
    final int suffixLength = alias.length() - PLACEHOLDER.length() - prefixLength;
    if (text.length() < prefixLength + suffixLength) {
      return Optional.empty();
    }
    final OptionalInt valueBegin = findValueBegin(alias, text, prefixLength);
    final OptionalInt textSuffixLength = findSuffixLength(alias, text, suffixLength, complex);
    if (valueBegin.isEmpty() || textSuffixLength.isEmpty()) {
      return Optional.empty();
    }
    final int valueEnd = text.length() - textSuffixLength.getAsInt();
    if (valueBegin.getAsInt() > valueEnd) {
      return Optional.empty();
    }
    final String value = text.substring(valueBegin.getAsInt(), valueEnd);
    if (ImageParameter.WIDTH.equals(magicWord.name())
        && !value.chars().allMatch(Character::isDigit)) {
      return Optional.empty();
    }
    final String target =
        alias.substring(0, prefixLength) + value + alias.substring(alias.length() - suffixLength);
    return Optional.of(new OptionSuggestion(text, magicWord.name(), target, automatic));
  }

  private static OptionalInt findValueBegin(
      final String alias, final String text, final int prefixLength) {
    if (prefixLength == 0) {
      return OptionalInt.of(0);
    }
    final int separatorIndex = alias.indexOf(NAME_SEPARATOR);
    if (separatorIndex != prefixLength - 1) {
      return text.substring(0, prefixLength).equalsIgnoreCase(alias.substring(0, prefixLength))
          ? OptionalInt.of(prefixLength)
          : OptionalInt.empty();
    }
    if (!text.substring(0, separatorIndex).equalsIgnoreCase(alias.substring(0, separatorIndex))) {
      return OptionalInt.empty();
    }
    final int separatorPosition = skipSpaces(text, separatorIndex);
    if (separatorPosition >= text.length()
        || SEPARATORS_AFTER_NAME.indexOf(text.charAt(separatorPosition)) < 0) {
      return OptionalInt.empty();
    }
    return OptionalInt.of(skipSpaces(text, separatorPosition + 1));
  }

  private static int skipSpaces(final String text, final int from) {
    int index = from;
    while (index < text.length() && text.charAt(index) == ' ') {
      index++;
    }
    return index;
  }

  private static OptionalInt findSuffixLength(
      final String alias, final String text, final int suffixLength, final boolean complex) {
    if (suffixLength == 0) {
      return OptionalInt.of(0);
    }
    final String aliasSuffix = alias.substring(alias.length() - suffixLength);
    if (text.substring(text.length() - suffixLength).equalsIgnoreCase(aliasSuffix)) {
      return OptionalInt.of(suffixLength);
    }
    return complex && WIDTH_UNIT.equals(aliasSuffix)
        ? findWidthUnitMistakeLength(text)
        : OptionalInt.empty();
  }

  private static OptionalInt findWidthUnitMistakeLength(final String text) {
    int digitsEnd = 0;
    while (digitsEnd < text.length() && Character.isDigit(text.charAt(digitsEnd))) {
      digitsEnd++;
    }
    if (digitsEnd == 0) {
      return OptionalInt.empty();
    }
    final String unit = text.substring(digitsEnd).toLowerCase(Locale.ROOT);
    final boolean mistake =
        WIDTH_UNIT_MISTAKES.contains(unit)
            || (unit.length() == TWO && (unit.charAt(0) == 'p' || unit.charAt(1) == 'x'))
            || (unit.length() == THREE && unit.charAt(0) == 'p' && unit.charAt(TWO) == 'x');
    return mistake ? OptionalInt.of(unit.length()) : OptionalInt.empty();
  }
}
