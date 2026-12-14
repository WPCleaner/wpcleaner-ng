package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a104;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.IgnoredAreas;
import org.wpcleaner.lib.check.algorithm.InnermostFinder;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

@Component
public class CheckAlgorithm104 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 104;
  private static final String NAME_ATTRIBUTE = "name";
  private static final String GROUP_ATTRIBUTE = "group";
  private static final Set<String> CHECKED_ATTRIBUTES = Set.of(NAME_ATTRIBUTE, GROUP_ATTRIBUTE);
  private static final String QUOTES = "\"'";
  private static final char ESCAPE = '\\';
  private static final String TYPOGRAPHIC_QUOTES = "“”„‘’«»″";
  private static final String AUTOMATIC_TYPOGRAPHIC_QUOTES = "“”";
  private static final char QUOTE = '"';
  private static final char SLASH = '/';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final IgnoredAreas ignoredAreas = findIgnoredAreas(analysis);
    final InnermostFinder<TagElement> tags = new InnermostFinder<>(analysis.getTags());
    final RefNameContents refNames = new RefNameContents(analysis);
    return IntStream.iterate(
            text.indexOf(TagElement.TOKEN_START),
            index -> index >= 0,
            index -> text.indexOf(TagElement.TOKEN_START, index + 1))
        .filter(index -> !ignoredAreas.contains(index))
        .mapToObj(index -> analyzeTagStart(text, refNames, index, tags.find(index).orElse(null)))
        .flatMap(Optional::stream)
        .toList();
  }

  private static IgnoredAreas findIgnoredAreas(final PageAnalysis analysis) {
    return new IgnoredAreas(
        TextExclusions.of(analysis),
        analysis.getCompleteTags().stream()
            .filter(
                tag -> HtmlTagType.CODE.getNormalizedName().equals(tag.startTag().normalizedName()))
            .<Element>map(tag -> tag)
            .toList());
  }

  private static Optional<CheckError> analyzeTagStart(
      final String text,
      final RefNameContents refNames,
      final int index,
      @Nullable final TagElement tag) {
    if (tag != null && tag.begin() < index) {
      return isUnreportedRef(text, refNames, tag)
          ? analyzeTagStartInsideRef(text, index, tag)
          : analyzeUnparsedTagStart(text, index);
    }
    if (tag != null && !isBrokenRef(text, tag)) {
      return isRef(tag)
          ? analyzeAttributeValues(text, refNames, tag).or(() -> analyzeTagEnd(text, tag))
          : Optional.empty();
    }
    if (tag != null && hasOnlyEmptyName(tag)) {
      return Optional.of(
          new CheckError(
              ALGORITHM_NUMBER,
              tag.begin(),
              tag.end(),
              List.of(new Replacement(RefNameReplacements.REF_WITHOUT_NAME, true))));
    }
    return analyzeUnparsedTagStart(text, index);
  }

  private static Optional<CheckError> analyzeUnparsedTagStart(final String text, final int index) {
    return RefNameTag.find(text, index)
        .map(
            refName ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    refName.begin(),
                    refName.end(),
                    RefNameReplacements.compute(text, refName)));
  }

  private static Optional<CheckError> analyzeTagStartInsideRef(
      final String text, final int index, final TagElement enclosingRef) {
    return RefNameTag.find(text, index)
        .map(
            refName ->
                new CheckError(
                    ALGORITHM_NUMBER, enclosingRef.begin(), enclosingRef.end(), List.of()));
  }

  private static Optional<CheckError> analyzeAttributeValues(
      final String text, final RefNameContents refNames, final TagElement tag) {
    for (final TagAttribute attribute : tag.attributes()) {
      final Optional<List<Replacement>> replacements =
          suggestQuotedValue(text, refNames, tag, attribute);
      if (replacements.isPresent()) {
        return Optional.of(
            new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), replacements.orElseThrow()));
      }
    }
    return Optional.empty();
  }

  private static Optional<List<Replacement>> suggestQuotedValue(
      final String text,
      final RefNameContents refNames,
      final TagElement tag,
      final TagAttribute attribute) {
    final String value = attribute.value();
    if (value == null || !CHECKED_ATTRIBUTES.contains(attribute.name().toLowerCase(Locale.ROOT))) {
      return Optional.empty();
    }
    if (isSurroundedByTypographicQuotes(text, attribute, value)) {
      return Optional.of(List.of(withStraightQuotes(text, refNames, tag, attribute, value)));
    }
    if (GROUP_ATTRIBUTE.equalsIgnoreCase(attribute.name())
        && !value.isEmpty()
        && isInvalidValue(text, attribute, value)) {
      return Optional.of(
          isGuessableValue(value)
              ? List.of(withBalancedQuotes(text, tag, attribute, value))
              : List.of());
    }
    return Optional.empty();
  }

  private static Optional<CheckError> analyzeTagEnd(final String text, final TagElement tag) {
    return RefTagEndReplacements.compute(text, tag)
        .map(
            replacement ->
                new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of(replacement)));
  }

  private static boolean isGuessableValue(final String value) {
    return value
        .chars()
        .noneMatch(
            character ->
                Character.isWhitespace(character)
                    || character == SLASH
                    || QUOTES.indexOf(character) >= 0);
  }

  private static boolean isSurroundedByTypographicQuotes(
      final String text, final TagAttribute attribute, final String value) {
    return value.length() > 2
        && !hasOpeningQuote(text, attribute)
        && TYPOGRAPHIC_QUOTES.indexOf(value.charAt(0)) >= 0
        && TYPOGRAPHIC_QUOTES.indexOf(value.charAt(value.length() - 1)) >= 0;
  }

  private static Replacement withStraightQuotes(
      final String text,
      final RefNameContents refNames,
      final TagElement tag,
      final TagAttribute attribute,
      final String value) {
    final String unquotedValue = value.substring(1, value.length() - 1);
    final boolean automatic =
        AUTOMATIC_TYPOGRAPHIC_QUOTES.indexOf(value.charAt(0)) >= 0
            && AUTOMATIC_TYPOGRAPHIC_QUOTES.indexOf(value.charAt(value.length() - 1)) >= 0
            && (!NAME_ATTRIBUTE.equalsIgnoreCase(attribute.name())
                || refNames.canRename(value, unquotedValue));
    return new Replacement(
        withQuotedValue(
            text,
            tag,
            attribute.valueBegin(),
            attribute.valueBegin() + value.length(),
            unquotedValue),
        automatic);
  }

  private static Replacement withBalancedQuotes(
      final String text, final TagElement tag, final TagAttribute attribute, final String value) {
    final int valueEnd = attribute.valueBegin() + value.length();
    final int quotedBegin =
        hasOpeningQuote(text, attribute) ? attribute.valueBegin() - 1 : attribute.valueBegin();
    final int quotedEnd = isFollowedByQuote(text, valueEnd) ? valueEnd + 1 : valueEnd;
    return new Replacement(
        withQuotedValue(text, tag, quotedBegin, quotedEnd, value),
        value.chars().allMatch(Character::isLetterOrDigit));
  }

  private static String withQuotedValue(
      final String text,
      final TagElement tag,
      final int quotedBegin,
      final int quotedEnd,
      final String value) {
    return text.substring(tag.begin(), quotedBegin)
        + QUOTE
        + value
        + QUOTE
        + text.substring(quotedEnd, tag.end());
  }

  private static boolean isUnreportedRef(
      final String text, final RefNameContents refNames, final TagElement tag) {
    return isRef(tag) && analyzeTagStart(text, refNames, tag.begin(), tag).isEmpty();
  }

  private static boolean isRef(final TagElement tag) {
    return WikiTagType.REF.getNormalizedName().equals(tag.normalizedName());
  }

  private static boolean isBrokenRef(final String text, final TagElement tag) {
    return isRef(tag)
        && tag.attributes().stream()
            .anyMatch(
                attribute ->
                    attribute.value() == null
                        || (NAME_ATTRIBUTE.equalsIgnoreCase(attribute.name())
                            && isInvalidValue(text, attribute, attribute.value())));
  }

  private static boolean hasOnlyEmptyName(final TagElement tag) {
    return tag.kind() == TagKind.START
        && tag.attributes().size() == 1
        && NAME_ATTRIBUTE.equalsIgnoreCase(tag.attributes().getFirst().name())
        && "".equals(tag.attributes().getFirst().value());
  }

  private static boolean isInvalidValue(
      final String text, final TagAttribute attribute, final String value) {
    if (value.isEmpty()) {
      return true;
    }
    if (!hasOpeningQuote(text, attribute)) {
      return isFollowedByQuote(text, attribute.valueBegin() + value.length());
    }
    return hasUnbalancedQuotes(text, attribute.valueBegin() - 1, attribute.valueBegin(), value);
  }

  private static boolean hasOpeningQuote(final String text, final TagAttribute attribute) {
    final int openingQuote = attribute.valueBegin() - 1;
    return openingQuote >= 0
        && QUOTES.indexOf(text.charAt(openingQuote)) >= 0
        && (openingQuote == 0 || text.charAt(openingQuote - 1) != ESCAPE);
  }

  private static boolean isFollowedByQuote(final String text, final int valueEnd) {
    return valueEnd < text.length() && QUOTES.indexOf(text.charAt(valueEnd)) >= 0;
  }

  private static boolean hasUnbalancedQuotes(
      final String text, final int openingQuote, final int valueBegin, final String value) {
    final int closingQuote = valueBegin + value.length();
    return closingQuote >= text.length() || text.charAt(closingQuote) != text.charAt(openingQuote);
  }
}
