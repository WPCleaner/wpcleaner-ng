package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a052;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.category.CategoryElement;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.function.FunctionElement;

final class CategoriesMove {

  private static final String DEFAULT_SORT = "defaultsort";
  private static final char LINE_END = '\n';
  private static final char SPACE = ' ';
  private static final int BRACES_LENGTH = 2;

  private CategoriesMove() {}

  static String apply(final PageAnalysis analysis) {
    final String text = analysis.getText();
    if (analysis.getTitles().isEmpty()) {
      return text;
    }
    final int lastTitleBegin = analysis.getTitles().getLast().begin();
    final List<Element> excludedAreas =
        Stream.of(analysis.getTemplates(), analysis.getFunctions(), analysis.getIncludeAreas())
            .<Element>flatMap(List::stream)
            .toList();
    final List<CategoryElement> movedCategories =
        analysis.getCategories().stream()
            .filter(category -> category.begin() < lastTitleBegin)
            .filter(category -> !category.isInsideOne(excludedAreas))
            .filter(category -> findMovedEnd(analysis, category).isPresent())
            .toList();
    if (movedCategories.isEmpty()) {
      return text;
    }
    final Optional<FunctionElement> defaultSort =
        findDefaultSort(analysis).filter(function -> !isInsideOther(function, excludedAreas));
    final Optional<FunctionElement> defaultSortAfter =
        defaultSort.filter(function -> function.begin() > lastTitleBegin);
    final List<Element> movedElements =
        Stream.<Element>concat(
                movedCategories.stream(),
                defaultSort
                    .filter(function -> function.begin() < movedCategories.getLast().begin())
                    .filter(function -> findMovedEnd(analysis, function).isPresent())
                    .stream())
            .sorted(Element.COMPARATOR)
            .toList();
    final int position =
        defaultSortAfter
            .map(function -> lineEndAfter(text, function.end()))
            .orElseGet(() -> findFirstAfter(analysis, lastTitleBegin, excludedAreas));
    return move(analysis, movedElements, position);
  }

  private static Optional<FunctionElement> findDefaultSort(final PageAnalysis analysis) {
    final String text = analysis.getText();
    return analysis.getFunctions().stream()
        .filter(function -> DEFAULT_SORT.equals(function.magicWord()))
        .reduce((first, second) -> second)
        .filter(function -> function.parameters().size() == 1)
        .filter(
            function ->
                text.substring(function.begin() + BRACES_LENGTH, function.end() - BRACES_LENGTH)
                    .chars()
                    .noneMatch(character -> character == '{' || character == '}'));
  }

  private static boolean isInsideOther(
      final FunctionElement function, final List<Element> excludedAreas) {
    return excludedAreas.stream()
        .filter(area -> !area.equals(function))
        .anyMatch(function::isInside);
  }

  private static int findFirstAfter(
      final PageAnalysis analysis, final int lastTitleBegin, final List<Element> excludedAreas) {
    return Stream.concat(analysis.getCategories().stream(), analysis.getLanguageLinks().stream())
        .filter(element -> element.begin() > lastTitleBegin)
        .filter(element -> !element.isInsideOne(excludedAreas))
        .mapToInt(Element::begin)
        .min()
        .orElse(analysis.getText().length());
  }

  private static Optional<Integer> findMovedEnd(
      final PageAnalysis analysis, final Element element) {
    final String text = analysis.getText();
    if (element.begin() > 0 && text.charAt(element.begin() - 1) != LINE_END) {
      return Optional.empty();
    }
    final int afterSpaces = skipSpaces(text, element.end());
    final int movedEnd =
        analysis.getComments().stream()
            .filter(comment -> comment.begin() == afterSpaces)
            .findFirst()
            .map(CommentElement::end)
            .orElse(element.end());
    final int lineEnd = skipSpaces(text, movedEnd);
    return lineEnd == text.length() || text.charAt(lineEnd) == LINE_END
        ? Optional.of(movedEnd)
        : Optional.empty();
  }

  private static String move(
      final PageAnalysis analysis, final List<Element> movedElements, final int position) {
    final String text = analysis.getText();
    final StringBuilder result = new StringBuilder();
    final List<String> movedLines = new ArrayList<>();
    int lastIndex = 0;
    for (final Element element : movedElements) {
      final int movedEnd = findMovedEnd(analysis, element).orElse(element.end());
      result.append(text, lastIndex, element.begin());
      lastIndex = lineEndAfter(text, skipSpaces(text, movedEnd));
      if (!(element instanceof final CategoryElement category && category.name().isEmpty())) {
        movedLines.add(text.substring(element.begin(), movedEnd));
      }
    }
    result.append(text, lastIndex, position);
    if (!movedLines.isEmpty()) {
      appendLineEnd(result);
      result.append(String.join(String.valueOf(LINE_END), movedLines));
    }
    if (position < text.length()) {
      appendLineEnd(result);
      result.append(text, position, text.length());
    }
    return result.toString();
  }

  private static void appendLineEnd(final StringBuilder result) {
    if (!result.isEmpty() && result.charAt(result.length() - 1) != LINE_END) {
      result.append(LINE_END);
    }
  }

  private static int skipSpaces(final String text, final int begin) {
    int index = begin;
    while (index < text.length() && text.charAt(index) == SPACE) {
      index++;
    }
    return index;
  }

  private static int lineEndAfter(final String text, final int index) {
    return index < text.length() && text.charAt(index) == LINE_END ? index + 1 : index;
  }
}
