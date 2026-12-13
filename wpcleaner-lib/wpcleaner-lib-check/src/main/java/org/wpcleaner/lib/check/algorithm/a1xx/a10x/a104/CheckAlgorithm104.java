package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a104;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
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
  private static final String QUOTES = "\"'";
  private static final char ESCAPE = '\\';
  private static final String TYPOGRAPHIC_QUOTES = "“”„‘’«»″";
  private static final String AUTOMATIC_TYPOGRAPHIC_QUOTES = "“”";
  private static final char QUOTE = '"';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final IgnoredAreas ignoredAreas = findIgnoredAreas(analysis);
    final InnermostFinder<TagElement> tags = new InnermostFinder<>(analysis.getTags());
    return IntStream.iterate(
            text.indexOf(TagElement.TOKEN_START),
            index -> index >= 0,
            index -> text.indexOf(TagElement.TOKEN_START, index + 1))
        .filter(index -> !ignoredAreas.contains(index))
        .mapToObj(index -> analyzeTagStart(text, index, tags.find(index).orElse(null)))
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
      final String text, final int index, @Nullable final TagElement tag) {
    if (tag != null && tag.begin() < index) {
      return isUnreportedRef(text, tag)
          ? analyzeTagStartInsideRef(text, index, tag)
          : analyzeUnparsedTagStart(text, index);
    }
    if (tag != null && !isBrokenRef(text, tag)) {
      return isRef(tag) ? analyzeTypographicQuotes(text, tag) : Optional.empty();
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

  private static Optional<CheckError> analyzeTypographicQuotes(
      final String text, final TagElement tag) {
    for (final TagAttribute attribute : tag.attributes()) {
      final String value = attribute.value();
      if (value != null
          && NAME_ATTRIBUTE.equalsIgnoreCase(attribute.name())
          && isSurroundedByTypographicQuotes(text, attribute, value)) {
        return Optional.of(
            new CheckError(
                ALGORITHM_NUMBER,
                tag.begin(),
                tag.end(),
                List.of(withStraightQuotes(text, tag, attribute, value))));
      }
    }
    return Optional.empty();
  }

  private static boolean isSurroundedByTypographicQuotes(
      final String text, final TagAttribute attribute, final String value) {
    return value.length() > 2
        && !hasOpeningQuote(text, attribute)
        && TYPOGRAPHIC_QUOTES.indexOf(value.charAt(0)) >= 0
        && TYPOGRAPHIC_QUOTES.indexOf(value.charAt(value.length() - 1)) >= 0;
  }

  private static Replacement withStraightQuotes(
      final String text, final TagElement tag, final TagAttribute attribute, final String value) {
    final String unquotedValue = value.substring(1, value.length() - 1);
    final boolean automatic =
        AUTOMATIC_TYPOGRAPHIC_QUOTES.indexOf(value.charAt(0)) >= 0
            && AUTOMATIC_TYPOGRAPHIC_QUOTES.indexOf(value.charAt(value.length() - 1)) >= 0;
    return new Replacement(
        text.substring(tag.begin(), attribute.valueBegin())
            + QUOTE
            + unquotedValue
            + QUOTE
            + text.substring(attribute.valueBegin() + value.length(), tag.end()),
        automatic);
  }

  private static boolean isUnreportedRef(final String text, final TagElement tag) {
    return isRef(tag) && analyzeTagStart(text, tag.begin(), tag).isEmpty();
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
                            && isInvalidName(text, attribute, attribute.value())));
  }

  private static boolean hasOnlyEmptyName(final TagElement tag) {
    return tag.kind() == TagKind.START
        && tag.attributes().size() == 1
        && NAME_ATTRIBUTE.equalsIgnoreCase(tag.attributes().getFirst().name())
        && "".equals(tag.attributes().getFirst().value());
  }

  private static boolean isInvalidName(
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
