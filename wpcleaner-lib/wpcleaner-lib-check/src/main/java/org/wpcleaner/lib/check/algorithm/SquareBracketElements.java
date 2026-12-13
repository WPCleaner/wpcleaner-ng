package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;

public final class SquareBracketElements {

  private static final String LINK_START = "[[";
  private static final String LINK_END = "]]";
  private static final char PIPE = '|';
  private static final String CURLY_BRACKETS = "{}";
  private static final String TEMPLATE_START = "{{";

  private SquareBracketElements() {}

  public static List<Element> of(final PageAnalysis analysis) {
    final List<Element> curlyBracketElements = findCurlyBracketElements(analysis);
    return Stream.<List<? extends Element>>of(
            analysis.getInternalLinks().stream()
                .filter(link -> !hasInvalidTitle(link))
                .filter(
                    link -> !hasCurlyBracketElementInTarget(analysis, link, curlyBracketElements))
                .filter(link -> !hasUnknownTemplateStartInTarget(analysis, link))
                .toList(),
            analysis.getImages(),
            analysis.getCategories(),
            analysis.getLanguageLinks(),
            analysis.getInterwikiLinks().stream()
                .filter(
                    link -> !hasCurlyBracketElementInTarget(analysis, link, curlyBracketElements))
                .filter(link -> !hasUnknownTemplateStartInTarget(analysis, link))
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

  private static List<Element> findCurlyBracketElements(final PageAnalysis analysis) {
    return Stream.<List<? extends Element>>of(analysis.getTemplates(), analysis.getParameters())
        .<Element>flatMap(List::stream)
        .toList();
  }

  private static boolean hasCurlyBracketElementInTarget(
      final PageAnalysis analysis, final Element link, final List<Element> curlyBracketElements) {
    final String text = analysis.getText();
    final int targetBegin = link.begin() + LINK_START.length();
    return curlyBracketElements.stream()
        .filter(element -> targetBegin <= element.begin() && element.begin() < link.end())
        .min(Element.COMPARATOR)
        .filter(first -> text.indexOf(PIPE, targetBegin, first.begin()) < 0)
        .filter(
            first -> first.begin() != targetBegin || first.end() != link.end() - LINK_END.length())
        .isPresent();
  }

  private static boolean hasUnknownTemplateStartInTarget(
      final PageAnalysis analysis, final Element link) {
    final String text = analysis.getText();
    final List<Element> knownCurlyBracketElements =
        Stream.<List<? extends Element>>of(
                analysis.getTemplates(), analysis.getFunctions(), analysis.getParameters())
            .<Element>flatMap(List::stream)
            .filter(element -> link.begin() < element.begin() && element.begin() < link.end())
            .toList();
    final int targetEnd = link.end() - LINK_END.length();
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
}
