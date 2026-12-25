package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a544;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.analysis.template.TemplateElement;

record TemplatePairs(Map<PageTitle, ClosingTemplates> closingTemplates) {

  TemplatePairs {
    closingTemplates = Map.copyOf(closingTemplates);
  }

  static TemplatePairs of(
      final PageTitleNormalizer titleNormalizer,
      final Map<String, List<String>> closingNamesByOpeningName) {
    final Map<PageTitle, ClosingTemplates> closingTemplates = new HashMap<>();
    closingNamesByOpeningName.forEach(
        (openingName, closingNames) ->
            titleNormalizer
                .normalizeTemplateTitle(openingName)
                .ifPresent(
                    opening ->
                        closingTemplates.merge(
                            opening,
                            new ClosingTemplates(
                                closingNames.getFirst(),
                                titleNormalizer.normalizeTemplateTitles(closingNames)),
                            ClosingTemplates::merge)));
    return new TemplatePairs(closingTemplates);
  }

  List<UnclosedTemplate> findUnclosed(final List<TemplateElement> templates) {
    if (closingTemplates.isEmpty()) {
      return List.of();
    }
    final Deque<OpenedTemplate> opened = new ArrayDeque<>();
    templates.stream()
        .sorted(Comparator.comparingInt(TemplateElement::begin))
        .forEach(
            template -> {
              if (!closeLastOpened(opened, template.title())) {
                open(opened, template);
              }
            });
    return opened.stream()
        .map(
            openedTemplate ->
                new UnclosedTemplate(
                    openedTemplate.template(), openedTemplate.closing().preferred()))
        .toList();
  }

  private void open(final Deque<OpenedTemplate> opened, final TemplateElement template) {
    final ClosingTemplates closing = closingTemplates.get(template.title());
    if (closing != null) {
      opened.addLast(new OpenedTemplate(template, closing));
    }
  }

  private static boolean closeLastOpened(
      final Deque<OpenedTemplate> opened, final PageTitle title) {
    final Iterator<OpenedTemplate> fromLastOpened = opened.descendingIterator();
    while (fromLastOpened.hasNext()) {
      if (fromLastOpened.next().closing().titles().contains(title)) {
        fromLastOpened.remove();
        return true;
      }
    }
    return false;
  }

  record ClosingTemplates(String preferred, Set<PageTitle> titles) {

    ClosingTemplates {
      titles = Set.copyOf(titles);
    }

    private ClosingTemplates merge(final ClosingTemplates other) {
      return new ClosingTemplates(
          preferred,
          Stream.concat(titles.stream(), other.titles.stream()).collect(Collectors.toSet()));
    }
  }

  private record OpenedTemplate(TemplateElement template, ClosingTemplates closing) {}
}
