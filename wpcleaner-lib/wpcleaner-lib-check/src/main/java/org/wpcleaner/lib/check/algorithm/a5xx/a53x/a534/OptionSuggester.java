package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageParameter;

final class OptionSuggester {

  private static final String EXTRA_CHARACTERS = "abcdefghijklmnopqrstuvwxyz=";
  private static final Set<String> WIDTH_SUFFIXES =
      Set.of("p", "x", "px", "xp", "dpx", "ppx", "xpx");
  private static final int AUTOMATIC_WIDTH_DIGITS = 3;
  private static final int SHORT_WIDTH_DIGITS = 2;
  private static final char VALUE_SEPARATOR = '=';

  private final PageAnalysis analysis;
  private final AliasMatcher aliasMatcher;

  OptionSuggester(final PageAnalysis analysis) {
    this.analysis = analysis;
    this.aliasMatcher = new AliasMatcher(analysis);
  }

  Optional<OptionSuggestion> suggest(
      final ImageParameter parameter, final List<ImageParameter> parameters) {
    final String initialText = parameter.value().strip();
    final Optional<OptionSuggestion> suggestion = findSuggestion(initialText);
    if (suggestion.isEmpty() && parameter.magicWord() == null) {
      final Optional<OptionSuggestion> asAlternativeText =
          suggestForSecondDescription(parameter, parameters, initialText);
      if (asAlternativeText.isPresent()) {
        return asAlternativeText;
      }
    }
    return suggestion.map(found -> avoidConflict(found, parameter, parameters));
  }

  private Optional<OptionSuggestion> suggestForSecondDescription(
      final ImageParameter parameter,
      final List<ImageParameter> parameters,
      final String initialText) {
    final Optional<String> otherDescription =
        parameters.stream()
            .filter(other -> !other.equals(parameter) && other.magicWord() == null)
            .map(ImageParameter::value)
            .reduce((first, second) -> second);
    if (otherDescription.isEmpty()) {
      return Optional.empty();
    }
    if (otherDescription.get().equals(initialText)) {
      return Optional.of(OptionSuggestion.removal(initialText, true));
    }
    final boolean hasAlternativeText =
        parameters.stream().anyMatch(other -> ImageOptionKinds.ALT.equals(other.magicWord()));
    return hasAlternativeText
        ? Optional.empty()
        : alternativeTextAlias()
            .map(
                alias ->
                    new OptionSuggestion(
                        initialText,
                        ImageOptionKinds.ALT,
                        alias.replace(AliasMatcher.PLACEHOLDER, initialText),
                        false));
  }

  private Optional<String> alternativeTextAlias() {
    return analysis
        .getMagicWord(ImageOptionKinds.ALT)
        .flatMap(
            magicWord ->
                magicWord.aliases().stream()
                    .filter(alias -> alias.contains(AliasMatcher.PLACEHOLDER))
                    .findFirst());
  }

  private static OptionSuggestion avoidConflict(
      final OptionSuggestion suggestion,
      final ImageParameter parameter,
      final List<ImageParameter> parameters) {
    final String targetMagicWord = suggestion.targetMagicWord();
    if (targetMagicWord == null) {
      return suggestion;
    }
    boolean parameterFound = false;
    for (final ImageParameter other : parameters) {
      if (other.equals(parameter)) {
        parameterFound = true;
      } else if (other.magicWord() != null) {
        if (targetMagicWord.equals(other.magicWord())) {
          return OptionSuggestion.removal(suggestion.initialText(), true);
        }
        if (ImageOptionKinds.sameExclusiveGroup(targetMagicWord, other.magicWord())) {
          return OptionSuggestion.removal(suggestion.initialText(), !parameterFound);
        }
      }
    }
    return suggestion;
  }

  private Optional<OptionSuggestion> findSuggestion(final String initialText) {
    return findKnownMistake(initialText, true)
        .or(() -> findKnownMistake(initialText, false))
        .or(() -> findWidthMistake(initialText))
        .or(() -> aliasMatcher.match(initialText, true, true))
        .or(() -> findApproximate(initialText));
  }

  private Optional<OptionSuggestion> findKnownMistake(
      final String initialText, final boolean sameCase) {
    return KnownMistakes.ALL.stream()
        .filter(
            mistake ->
                sameCase
                    ? initialText.equals(mistake.initialText())
                    : initialText.equalsIgnoreCase(mistake.initialText()))
        .filter(this::isUsableOnWiki)
        .findFirst();
  }

  private boolean isUsableOnWiki(final OptionSuggestion mistake) {
    final String targetMagicWord = mistake.targetMagicWord();
    return targetMagicWord == null
        || analysis
            .getMagicWord(targetMagicWord)
            .filter(magicWord -> magicWord.isPossibleAlias(mistake.targetText()))
            .isPresent();
  }

  private Optional<OptionSuggestion> findWidthMistake(final String initialText) {
    int digitsEnd = 0;
    while (digitsEnd < initialText.length() && isAsciiDigit(initialText.charAt(digitsEnd))) {
      digitsEnd++;
    }
    final String unit = initialText.substring(digitsEnd).strip();
    if (digitsEnd == 0 || !WIDTH_SUFFIXES.contains(unit)) {
      return Optional.empty();
    }
    final String digits = initialText.substring(0, digitsEnd);
    final boolean automatic =
        digitsEnd == AUTOMATIC_WIDTH_DIGITS
            || (digitsEnd == SHORT_WIDTH_DIGITS && unit.length() >= SHORT_WIDTH_DIGITS);
    return analysis
        .getMagicWord(ImageOptionKinds.WIDTH)
        .flatMap(
            magicWord ->
                magicWord.aliases().stream()
                    .filter(alias -> alias.contains(AliasMatcher.PLACEHOLDER))
                    .findFirst())
        .map(
            alias ->
                new OptionSuggestion(
                    initialText,
                    ImageOptionKinds.WIDTH,
                    alias.replace(AliasMatcher.PLACEHOLDER, digits),
                    automatic));
  }

  private static boolean isAsciiDigit(final char character) {
    return character >= '0' && character <= '9';
  }

  private Optional<OptionSuggestion> findApproximate(final String initialText) {
    final int nameEnd =
        initialText.indexOf(VALUE_SEPARATOR) < 0
            ? initialText.length()
            : initialText.indexOf(VALUE_SEPARATOR);
    return IntStream.range(0, nameEnd)
        .boxed()
        .flatMap(index -> variants(initialText, index, nameEnd))
        .map(variant -> aliasMatcher.match(variant, false, false))
        .flatMap(Optional::stream)
        .findFirst();
  }

  private static Stream<String> variants(final String text, final int index, final int nameEnd) {
    final Stream<String> withAddedCharacter =
        EXTRA_CHARACTERS
            .chars()
            .mapToObj(
                character -> text.substring(0, index) + (char) character + text.substring(index));
    final Stream<String> withReplacedCharacter =
        EXTRA_CHARACTERS
            .chars()
            .mapToObj(
                character ->
                    text.substring(0, index) + (char) character + text.substring(index + 1));
    final Stream<String> withRemovedCharacter =
        nameEnd > 1
            ? Stream.of(text.substring(0, index) + text.substring(index + 1))
            : Stream.empty();
    return Stream.of(withAddedCharacter, withReplacedCharacter, withRemovedCharacter)
        .flatMap(texts -> texts);
  }
}
