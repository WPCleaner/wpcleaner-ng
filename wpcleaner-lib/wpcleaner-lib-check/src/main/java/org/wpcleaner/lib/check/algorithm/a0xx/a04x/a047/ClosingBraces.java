package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a047;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.IgnoredAreas;

record ClosingBraces(
    PageAnalysis analysis,
    IgnoredAreas ignoredAreas,
    List<Element> curlyBracketElements,
    Set<Integer> closingPositions,
    List<CompleteTagElement> references) {

  private static final String LINK_START = "[[";
  private static final String LINK_END = "]]";
  private static final String TABLE_END = "|}";
  private static final String PARAMETER_END = "}}}";
  private static final String ENCODED_CURLY_OPEN = "%7B";
  private static final String ENCODED_CURLY_CLOSE = "%7D";
  private static final char SQUARE_OPEN = '[';
  private static final char SQUARE_CLOSE = ']';
  private static final char CURLY_OPEN = '{';
  private static final char CURLY_CLOSE = '}';
  private static final char LINE_END = '\n';

  ClosingBraces {
    curlyBracketElements = List.copyOf(curlyBracketElements);
    closingPositions = Set.copyOf(closingPositions);
    references = List.copyOf(references);
  }

  static ClosingBraces of(final PageAnalysis analysis, final IgnoredAreas ignoredAreas) {
    final List<Element> curlyBracketElements =
        Stream.<List<? extends Element>>of(
                analysis.getTemplates(), analysis.getFunctions(), analysis.getParameters())
            .<Element>flatMap(List::stream)
            .toList();
    return new ClosingBraces(
        analysis,
        ignoredAreas,
        curlyBracketElements,
        findClosingPositions(analysis),
        analysis.getCompleteTags().stream()
            .filter(
                tag -> WikiTagType.REF.getNormalizedName().equals(tag.startTag().normalizedName()))
            .toList());
  }

  private static Set<Integer> findClosingPositions(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final Stream<Element> templatesAndFunctions =
        Stream.<List<? extends Element>>of(analysis.getTemplates(), analysis.getFunctions())
            .flatMap(List::stream);
    final Stream<IntStream> templateEnds =
        templatesAndFunctions.map(
            element ->
                IntStream.range(
                    element.end() - CheckAlgorithm047.TEMPLATE_END.length(), element.end()));
    final Stream<IntStream> parameterEnds =
        analysis.getParameters().stream()
            .map(
                parameter ->
                    IntStream.range(parameter.end() - PARAMETER_END.length(), parameter.end()));
    final Stream<IntStream> tableEnds =
        analysis.getTables().stream()
            .filter(table -> text.startsWith(TABLE_END, table.end() - TABLE_END.length()))
            .map(table -> IntStream.of(table.end() - 1));
    return Stream.of(templateEnds, parameterEnds, tableEnds)
        .flatMap(ends -> ends)
        .flatMapToInt(ends -> ends)
        .boxed()
        .collect(Collectors.toSet());
  }

  boolean isClosingElement(final int index) {
    return closingPositions.contains(index);
  }

  boolean isIgnored(final int index) {
    return ignoredAreas.contains(index);
  }

  Optional<CheckError> createError(final int index) {
    final Optional<ExternalLinkElement> externalLink = findExternalLink(index);
    if (externalLink.isPresent()) {
      return Optional.of(createExternalLinkError(externalLink.get()));
    }
    final OptionalInt opening = findOpening(index);
    if (opening.isEmpty()) {
      return Optional.of(createDeletionError(index));
    }
    final String text = analysis.getText();
    final int open = opening.getAsInt();
    if (text.charAt(open) == SQUARE_OPEN) {
      return Optional.of(createSquareError(open, index));
    }
    if (isAt(text, open - 1, CURLY_OPEN)) {
      return Optional.empty();
    }
    return Optional.of(createSingleCurlyError(open, index));
  }

  private Optional<ExternalLinkElement> findExternalLink(final int index) {
    return analysis.getExternalLinks().stream()
        .filter(ExternalLinkElement::bracketed)
        .filter(link -> link.begin() < index)
        .filter(link -> index < link.begin() + 1 + link.target().length())
        .findFirst();
  }

  private CheckError createExternalLinkError(final ExternalLinkElement link) {
    final int targetEnd = link.begin() + 1 + link.target().length();
    final StringBuilder replacement = new StringBuilder();
    for (int position = link.begin(); position < link.end(); position++) {
      replacement.append(
          position < targetEnd ? encode(position) : analysis.getText().charAt(position));
    }
    return new CheckError(
        CheckAlgorithm047.ALGORITHM_NUMBER,
        link.begin(),
        link.end(),
        List.of(new Replacement(replacement.toString(), false)));
  }

  private String encode(final int position) {
    final char character = analysis.getText().charAt(position);
    if (isInsideCurlyBracketElement(position)) {
      return String.valueOf(character);
    }
    if (character == CURLY_OPEN) {
      return ENCODED_CURLY_OPEN;
    }
    if (character == CURLY_CLOSE) {
      return ENCODED_CURLY_CLOSE;
    }
    return String.valueOf(character);
  }

  private boolean isInsideCurlyBracketElement(final int position) {
    return curlyBracketElements.stream()
        .anyMatch(element -> element.begin() <= position && position < element.end());
  }

  private OptionalInt findOpening(final int index) {
    final String text = analysis.getText();
    final int minBegin = findMinBegin(index);
    for (int position = index - 1; position >= minBegin; position--) {
      final char character = text.charAt(position);
      if (character == LINE_END || character == SQUARE_CLOSE || character == CURLY_CLOSE) {
        return OptionalInt.empty();
      }
      if (character == CURLY_OPEN || character == SQUARE_OPEN) {
        return OptionalInt.of(position);
      }
    }
    return OptionalInt.empty();
  }

  private int findMinBegin(final int index) {
    return references.stream()
        .filter(reference -> reference.startTag().end() <= index)
        .filter(reference -> index < reference.endTag().begin())
        .map(reference -> reference.startTag().end())
        .reduce(0, Math::max);
  }

  private CheckError createSingleCurlyError(final int open, final int index) {
    final int end = index + CheckAlgorithm047.TEMPLATE_END.length();
    return new CheckError(
        CheckAlgorithm047.ALGORITHM_NUMBER,
        open,
        end,
        List.of(new Replacement(CURLY_OPEN + analysis.getText().substring(open, end), false)));
  }

  private CheckError createSquareError(final int open, final int index) {
    final String text = analysis.getText();
    final int begin = isAt(text, open - 1, SQUARE_OPEN) ? open - 1 : open;
    final String content = text.substring(open + 1, index);
    return new CheckError(
        CheckAlgorithm047.ALGORITHM_NUMBER,
        begin,
        index + CheckAlgorithm047.TEMPLATE_END.length(),
        List.of(
            new Replacement(
                CheckAlgorithm047.TEMPLATE_START + content + CheckAlgorithm047.TEMPLATE_END, false),
            new Replacement(LINK_START + content + LINK_END, false)));
  }

  private CheckError createDeletionError(final int index) {
    return new CheckError(
        CheckAlgorithm047.ALGORITHM_NUMBER,
        index,
        index + CheckAlgorithm047.TEMPLATE_END.length(),
        List.of(new Replacement("", false)));
  }

  private static boolean isAt(final String text, final int index, final char character) {
    return index >= 0 && index < text.length() && text.charAt(index) == character;
  }
}
