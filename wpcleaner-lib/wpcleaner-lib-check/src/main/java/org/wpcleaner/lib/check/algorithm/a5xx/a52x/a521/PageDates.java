package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a521;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;

final class PageDates {

  private final PageAnalysis analysis;
  private final List<String> months;
  private final Map<Integer, Element> skippedElementsByBegin;
  private final Map<Integer, TemplateElement> templatesByBegin;

  PageDates(final PageAnalysis analysis, final List<String> months) {
    this.analysis = analysis;
    this.months =
        months.stream().sorted(Comparator.comparingInt(String::length).reversed()).toList();
    this.skippedElementsByBegin =
        Stream.<Element>concat(
                analysis.getComments().stream(), analysis.getClosedTags(WikiTagType.REF).stream())
            .collect(Collectors.toMap(Element::begin, Function.identity(), PageDates::longest));
    this.templatesByBegin =
        analysis.getTemplates().stream()
            .collect(Collectors.toMap(Element::begin, Function.identity(), PageDates::longest));
  }

  private static <T extends Element> T longest(final T first, final T second) {
    return first.end() >= second.end() ? first : second;
  }

  String text() {
    return analysis.getText();
  }

  Optional<Element> skippedElementAt(final int index) {
    return Optional.ofNullable(skippedElementsByBegin.get(index));
  }

  boolean hasDate(final int begin, final int end) {
    int index = begin;
    while (index < end) {
      final Optional<Element> skippedElement = skippedElementAt(index);
      if (skippedElement.isPresent()) {
        index = skippedElement.get().end();
      } else if (Character.isWhitespace(text().charAt(index))) {
        index++;
      } else {
        return true;
      }
    }
    return false;
  }

  Optional<String> monthAt(final int begin, final int end) {
    return months.stream()
        .filter(month -> begin + month.length() <= end && text().startsWith(month, begin))
        .findFirst();
  }

  Optional<TemplateElement> templateAt(final int index, final String name) {
    return Optional.ofNullable(templatesByBegin.get(index))
        .filter(
            template ->
                analysis
                    .normalizeTitle(name, CommonNamespaces.TEMPLATE.id)
                    .filter(template.title()::equals)
                    .isPresent());
  }
}
