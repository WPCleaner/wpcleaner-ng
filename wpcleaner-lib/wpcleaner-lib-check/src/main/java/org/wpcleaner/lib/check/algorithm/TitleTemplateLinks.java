package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.RelatedArea;

public record TitleTemplateLinks(Map<Integer, Link> byBegin, Map<Integer, Link> byEnd) {

  private static final String LINK_START = "[[";
  private static final String LINK_END = "]]";
  private static final char PIPE = '|';
  private static final char CURLY_BRACKET = '{';

  public TitleTemplateLinks {
    byBegin = Map.copyOf(byBegin);
    byEnd = Map.copyOf(byEnd);
  }

  public static TitleTemplateLinks of(
      final PageAnalysis analysis, final Set<PageTitle> titleTemplates) {
    if (analysis.getTemplates().stream()
        .noneMatch(template -> titleTemplates.contains(template.title()))) {
      return new TitleTemplateLinks(Map.of(), Map.of());
    }
    final Map<Integer, Element> curlyBracketElements =
        Stream.<List<? extends Element>>of(analysis.getTemplates(), analysis.getParameters())
            .<Element>flatMap(List::stream)
            .collect(
                Collectors.toMap(
                    Element::begin,
                    Function.identity(),
                    BinaryOperator.maxBy(Comparator.comparingInt(Element::end))));
    final List<Link> links =
        Stream.<List<? extends Element>>of(
                analysis.getInternalLinks(), analysis.getInterwikiLinks())
            .<Element>flatMap(List::stream)
            .flatMap(
                link ->
                    findLink(analysis.getText(), link, curlyBracketElements, titleTemplates)
                        .stream())
            .toList();
    return new TitleTemplateLinks(
        links.stream().collect(Collectors.toMap(link -> link.link().begin(), Function.identity())),
        links.stream().collect(Collectors.toMap(link -> link.link().end(), Function.identity())));
  }

  private static Optional<Link> findLink(
      final String text,
      final Element link,
      final Map<Integer, Element> curlyBracketElements,
      final Set<PageTitle> titleTemplates) {
    final int targetEnd = link.end() - LINK_END.length();
    if (!hasCurlyBracketBeforePipe(text, link.begin() + LINK_START.length(), targetEnd)) {
      return Optional.empty();
    }
    final List<Element> elementsInTarget = new ArrayList<>();
    int index = link.begin() + LINK_START.length();
    while (index < targetEnd && text.charAt(index) != PIPE) {
      final Element element = curlyBracketElements.get(index);
      if (element != null) {
        elementsInTarget.add(element);
        index = element.end();
      } else {
        index++;
      }
    }
    final List<TemplateElement> templates =
        elementsInTarget.stream()
            .filter(TemplateElement.class::isInstance)
            .map(TemplateElement.class::cast)
            .filter(template -> titleTemplates.contains(template.title()))
            .toList();
    if (templates.isEmpty() || templates.size() != elementsInTarget.size()) {
      return Optional.empty();
    }
    return Optional.of(new Link(link, templates));
  }

  private static boolean hasCurlyBracketBeforePipe(
      final String text, final int targetBegin, final int targetEnd) {
    final int curlyBracket = text.indexOf(CURLY_BRACKET, targetBegin, targetEnd);
    return curlyBracket >= 0 && text.indexOf(PIPE, targetBegin, curlyBracket) < 0;
  }

  public record Link(Element link, List<TemplateElement> templates) {

    public Link {
      templates = List.copyOf(templates);
    }

    public CheckError createFalsePositive(final int algorithm, final int begin, final int end) {
      return new CheckError(
          algorithm,
          begin,
          end,
          CheckErrorStatus.FALSE_POSITIVE,
          List.of(),
          templates.stream()
              .map(
                  template ->
                      new RelatedArea(
                          template.begin(), template.end(), GT._T("Template producing a title")))
              .toList());
    }
  }
}
