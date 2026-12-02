package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a045;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.languagelink.LanguageLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.DeletedArea;

@Component
public class CheckAlgorithm045 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 45;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(GlobalFix.firstReplacements(GT._T("Delete all"), this::analyze));
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() != CommonNamespaces.MAIN.id) {
      return List.of();
    }
    final int lastTitleOrCategoryEnd =
        Stream.concat(analysis.getTitles().stream(), analysis.getCategories().stream())
            .mapToInt(Element::end)
            .max()
            .orElse(0);
    final List<Element> conditionalAreas =
        Stream.<Element>concat(analysis.getTemplates().stream(), analysis.getFunctions().stream())
            .toList();
    return analysis.getLanguageLinks().stream()
        .collect(
            Collectors.groupingBy(
                CheckAlgorithm045::groupKey, LinkedHashMap::new, Collectors.toList()))
        .values()
        .stream()
        .flatMap(
            group -> {
              final LanguageLinkElement kept = findKeptLink(group, lastTitleOrCategoryEnd);
              return group.stream()
                  .filter(link -> !link.equals(kept))
                  .map(link -> createError(analysis.getText(), conditionalAreas, link, kept));
            })
        .sorted(Comparator.comparingInt(CheckError::begin))
        .toList();
  }

  private static LinkKey groupKey(final LanguageLinkElement link) {
    return new LinkKey(link.language(), PageTitleNormalizer.normalizeSpaces(link.target()));
  }

  private static LanguageLinkElement findKeptLink(
      final List<LanguageLinkElement> group, final int lastTitleOrCategoryEnd) {
    return group.stream()
        .filter(link -> link.begin() >= lastTitleOrCategoryEnd)
        .findFirst()
        .orElseGet(group::getLast);
  }

  private static CheckError createError(
      final String text,
      final List<Element> conditionalAreas,
      final LanguageLinkElement link,
      final LanguageLinkElement kept) {
    final DeletedArea area = DeletedArea.of(text, link);
    final boolean automatic =
        !link.isInsideOne(conditionalAreas) && !kept.isInsideOne(conditionalAreas);
    return new CheckError(
        ALGORITHM_NUMBER, area.begin(), area.end(), List.of(new Replacement("", automatic)));
  }

  private record LinkKey(String language, String target) {}
}
