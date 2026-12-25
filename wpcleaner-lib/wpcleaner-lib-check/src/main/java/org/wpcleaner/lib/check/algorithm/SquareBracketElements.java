package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;

public final class SquareBracketElements {

  private static final String LINK_START = "[[";
  private static final String LINK_END = "]]";
  private static final char PIPE = '|';
  private static final String CURLY_BRACKETS = "{}";
  private static final String TEMPLATE_START = "{{";
  private static final PageAnalysisCacheKey<List<Element>> CACHED_ELEMENTS =
      new PageAnalysisCacheKey<>(SquareBracketElements::findElements);

  private SquareBracketElements() {}

  public static List<Element> of(final PageAnalysis analysis) {
    return analysis.getCached(CACHED_ELEMENTS);
  }

  private static List<Element> findElements(final PageAnalysis analysis) {
    final ElementsByBegin curlyBracketElements = findCurlyBracketElements(analysis);
    final ElementsByBegin knownCurlyBracketElements = findKnownCurlyBracketElements(analysis);
    return Stream.<List<? extends Element>>of(
            analysis.getInternalLinks().stream()
                .filter(link -> !hasInvalidTitle(link))
                .filter(
                    link -> !hasCurlyBracketElementInTarget(analysis, link, curlyBracketElements))
                .filter(
                    link ->
                        !hasUnknownTemplateStartInTarget(analysis, link, knownCurlyBracketElements))
                .toList(),
            analysis.getImages(),
            analysis.getCategories(),
            analysis.getLanguageLinks(),
            analysis.getInterwikiLinks().stream()
                .filter(
                    link -> !hasCurlyBracketElementInTarget(analysis, link, curlyBracketElements))
                .filter(
                    link ->
                        !hasUnknownTemplateStartInTarget(analysis, link, knownCurlyBracketElements))
                .toList())
        .<Element>flatMap(List::stream)
        .toList();
  }

  public static boolean hasInvalidTitle(final InternalLinkElement link) {
    return link.title() == null && !link.target().isEmpty();
  }

  public static Optional<String> replaceCurlyBracketByPipe(
      final String text, final InternalLinkElement link) {
    if (!hasInvalidTitle(link) || link.text() != null) {
      return Optional.empty();
    }
    final String content =
        text.substring(link.begin() + LINK_START.length(), link.end() - LINK_END.length());
    final Matcher matcher = PageTitleNormalizer.INVALID_CHARACTERS.matcher(content);
    if (!matcher.find()) {
      return Optional.empty();
    }
    final int bracket = matcher.start();
    if (CURLY_BRACKETS.indexOf(content.charAt(bracket)) < 0
        || matcher.find()
        || content.substring(0, bracket).isBlank()
        || content.substring(bracket + 1).isBlank()) {
      return Optional.empty();
    }
    return Optional.of(
        LINK_START
            + content.substring(0, bracket)
            + PIPE
            + content.substring(bracket + 1)
            + LINK_END);
  }

  private static ElementsByBegin findCurlyBracketElements(final PageAnalysis analysis) {
    return ElementsByBegin.of(
        Stream.<List<? extends Element>>of(analysis.getTemplates(), analysis.getParameters())
            .<Element>flatMap(List::stream)
            .toList());
  }

  private static ElementsByBegin findKnownCurlyBracketElements(final PageAnalysis analysis) {
    return ElementsByBegin.of(
        Stream.<List<? extends Element>>of(
                analysis.getTemplates(), analysis.getFunctions(), analysis.getParameters())
            .<Element>flatMap(List::stream)
            .toList());
  }

  private static boolean hasCurlyBracketElementInTarget(
      final PageAnalysis analysis, final Element link, final ElementsByBegin curlyBracketElements) {
    final String text = analysis.getText();
    final int targetBegin = link.begin() + LINK_START.length();
    return hasTemplateStartBeforePipe(text, targetBegin, link.end() - LINK_END.length())
        && curlyBracketElements
            .firstBeginningBetween(targetBegin, link.end())
            .filter(first -> text.indexOf(PIPE, targetBegin, first.begin()) < 0)
            .filter(
                first ->
                    first.begin() != targetBegin || first.end() != link.end() - LINK_END.length())
            .isPresent();
  }

  private static boolean hasUnknownTemplateStartInTarget(
      final PageAnalysis analysis,
      final Element link,
      final ElementsByBegin allKnownCurlyBracketElements) {
    final String text = analysis.getText();
    final int targetEnd = link.end() - LINK_END.length();
    if (!hasTemplateStartBeforePipe(text, link.begin() + LINK_START.length(), targetEnd)) {
      return false;
    }
    final List<Element> knownCurlyBracketElements =
        allKnownCurlyBracketElements.beginningBetween(link.begin() + 1, link.end());
    int index = link.begin() + LINK_START.length();
    while (index < targetEnd && text.charAt(index) != PIPE) {
      final int current = index;
      final Optional<Element> knownElement =
          knownCurlyBracketElements.stream()
              .filter(element -> element.begin() <= current && current < element.end())
              .findFirst();
      if (knownElement.isPresent()) {
        index = knownElement.get().end();
      } else if (text.startsWith(TEMPLATE_START, index)) {
        return true;
      } else {
        index++;
      }
    }
    return false;
  }

  private static boolean hasTemplateStartBeforePipe(
      final String text, final int targetBegin, final int targetEnd) {
    final int templateStart = text.indexOf(TEMPLATE_START, targetBegin, targetEnd);
    return templateStart >= 0 && text.indexOf(PIPE, targetBegin, templateStart) < 0;
  }

  private static final class ElementsByBegin {

    private final List<Element> elements;
    private @Nullable List<Integer> cachedIndexesByBegin;

    private ElementsByBegin(final List<Element> elements) {
      this.elements = elements;
    }

    static ElementsByBegin of(final List<Element> elements) {
      return new ElementsByBegin(elements);
    }

    private List<Integer> indexesByBegin() {
      List<Integer> indexesByBegin = cachedIndexesByBegin;
      if (indexesByBegin == null) {
        indexesByBegin =
            IntStream.range(0, elements.size())
                .boxed()
                .sorted(Comparator.comparing(elements::get, Element.COMPARATOR))
                .toList();
        cachedIndexesByBegin = indexesByBegin;
      }
      return indexesByBegin;
    }

    Optional<Element> firstBeginningBetween(final int begin, final int end) {
      final int position = firstPositionBeginningAtOrAfter(begin);
      return Optional.of(position)
          .filter(found -> found < indexesByBegin().size())
          .map(this::elementAt)
          .filter(element -> element.begin() < end);
    }

    List<Element> beginningBetween(final int begin, final int end) {
      return IntStream.range(firstPositionBeginningAtOrAfter(begin), indexesByBegin().size())
          .takeWhile(position -> elementAt(position).begin() < end)
          .map(indexesByBegin()::get)
          .sorted()
          .mapToObj(elements::get)
          .toList();
    }

    private Element elementAt(final int position) {
      return elements.get(indexesByBegin().get(position));
    }

    private int firstPositionBeginningAtOrAfter(final int begin) {
      int low = 0;
      int high = indexesByBegin().size();
      while (low < high) {
        final int middle = (low + high) >>> 1;
        if (elementAt(middle).begin() < begin) {
          low = middle + 1;
        } else {
          high = middle;
        }
      }
      return low;
    }
  }
}
