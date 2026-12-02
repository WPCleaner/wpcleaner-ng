package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a043;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.protocol.Protocol;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

@Component
public class CheckAlgorithm043 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 43;
  private static final String TEMPLATE_START = "{{";
  private static final String TEMPLATE_END = "}}";
  private static final String LINK_START = "[[";
  private static final String LINK_END = "]]";
  private static final char CURLY_OPEN = '{';
  private static final char CURLY_CLOSE = '}';
  private static final char SQUARE_OPEN = '[';
  private static final char SQUARE_CLOSE = ']';
  private static final char LINE_END = '\n';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final TextExclusions exclusions = TextExclusions.of(analysis);
    final Set<Integer> curlyBracketBegins =
        Stream.<List<? extends Element>>of(analysis.getTemplates(), analysis.getFunctions())
            .<Element>flatMap(List::stream)
            .map(Element::begin)
            .collect(Collectors.toSet());
    final List<Element> ignoredElements =
        Stream.<List<? extends Element>>of(analysis.getCategories(), analysis.getTags())
            .<Element>flatMap(List::stream)
            .toList();
    final List<CompleteTagElement> references = findReferences(analysis);
    final List<CheckError> errors = new ArrayList<>();
    int index = text.indexOf(TEMPLATE_START);
    while (index >= 0) {
      if (!curlyBracketBegins.contains(index)
          && !isAt(text, index + TEMPLATE_START.length(), CURLY_OPEN)
          && !exclusions.contains(index)
          && !isInsideOne(ignoredElements, index)) {
        final int maxEnd = findMaxEnd(text, index, references);
        createError(analysis, index, maxEnd).ifPresent(errors::add);
      }
      index = text.indexOf(TEMPLATE_START, index + TEMPLATE_START.length());
    }
    return errors;
  }

  private static List<CompleteTagElement> findReferences(final PageAnalysis analysis) {
    return analysis.getCompleteTags().stream()
        .filter(tag -> WikiTagType.REF.getNormalizedName().equals(tag.startTag().normalizedName()))
        .toList();
  }

  private static int findMaxEnd(
      final String text, final int begin, final List<CompleteTagElement> references) {
    return references.stream()
        .filter(reference -> reference.startTag().end() <= begin)
        .filter(reference -> begin < reference.endTag().begin())
        .map(reference -> reference.endTag().begin())
        .reduce(text.length(), Math::min);
  }

  private static Optional<CheckError> createError(
      final PageAnalysis analysis, final int begin, final int maxEnd) {
    final String text = analysis.getText();
    final int nameBegin = begin + TEMPLATE_START.length();
    for (int index = nameBegin; index < maxEnd; index++) {
      final char character = text.charAt(index);
      if (character == LINE_END || character == SQUARE_OPEN || character == CURLY_OPEN) {
        break;
      }
      if (character == CURLY_CLOSE) {
        return isAt(text, index + 1, CURLY_CLOSE)
            ? Optional.empty()
            : Optional.of(createSingleCurlyError(analysis, begin, index));
      }
      if (character == SQUARE_CLOSE) {
        return Optional.of(createSquareError(text, begin, index));
      }
    }
    return Optional.of(
        new CheckError(ALGORITHM_NUMBER, begin, nameBegin, List.of(new Replacement("", false))));
  }

  private static CheckError createSingleCurlyError(
      final PageAnalysis analysis, final int begin, final int close) {
    final String text = analysis.getText();
    final String content = text.substring(begin + TEMPLATE_START.length(), close);
    final List<Replacement> replacements = new ArrayList<>();
    replacements.add(new Replacement(TEMPLATE_START + content + TEMPLATE_END, false));
    if (isProtocol(analysis.getProtocols(), content)) {
      replacements.add(new Replacement(SQUARE_OPEN + content + SQUARE_CLOSE, false));
    }
    return new CheckError(ALGORITHM_NUMBER, begin, close + 1, replacements);
  }

  private static CheckError createSquareError(final String text, final int begin, final int close) {
    final String content = text.substring(begin + TEMPLATE_START.length(), close);
    final int end = isAt(text, close + 1, SQUARE_CLOSE) ? close + 2 : close + 1;
    return new CheckError(
        ALGORITHM_NUMBER,
        begin,
        end,
        List.of(
            new Replacement(TEMPLATE_START + content + TEMPLATE_END, false),
            new Replacement(LINK_START + content + LINK_END, false)));
  }

  private static boolean isProtocol(final List<Protocol> protocols, final String value) {
    return protocols.stream()
        .anyMatch(
            protocol ->
                value.regionMatches(true, 0, protocol.value(), 0, protocol.value().length()));
  }

  private static boolean isInsideOne(final List<Element> elements, final int index) {
    return elements.stream().anyMatch(element -> element.begin() <= index && index < element.end());
  }

  private static boolean isAt(final String text, final int index, final char character) {
    return index < text.length() && text.charAt(index) == character;
  }
}
