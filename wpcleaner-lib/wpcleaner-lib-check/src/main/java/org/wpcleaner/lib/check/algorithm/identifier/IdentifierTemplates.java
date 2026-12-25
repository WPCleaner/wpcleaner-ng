package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;

public final class IdentifierTemplates {

  private static final PageAnalysisCacheKey<Map<PageTitle, List<TemplateElement>>>
      CACHED_TEMPLATES_BY_TITLE =
          new PageAnalysisCacheKey<>(
              analysis ->
                  analysis.getTemplates().stream()
                      .collect(Collectors.groupingBy(TemplateElement::title)));

  private IdentifierTemplates() {}

  public static <E extends IdentifierElement> List<E> scan(
      final PageAnalysis analysis,
      final IdentifierTemplateScanner<E> templateScanner,
      final List<IdentifierTemplate> templates,
      final List<IdentifierTemplate> helpNeededTemplates) {
    final List<E> templateIdentifiers = new ArrayList<>();
    templateIdentifiers.addAll(
        scanTemplates(analysis, templates, templateScanner::scanIdentifierTemplate));
    templateIdentifiers.addAll(
        scanTemplates(analysis, helpNeededTemplates, templateScanner::scanHelpNeededTemplate));
    return scanParameters(analysis, templateIdentifiers, templateScanner::scanIdentifierParameters);
  }

  private static <E> List<E> scanTemplates(
      final PageAnalysis analysis,
      final List<IdentifierTemplate> identifierTemplates,
      final BiFunction<TemplateElement, String, List<E>> templateScanner) {
    if (identifierTemplates.isEmpty()) {
      return List.of();
    }
    final Map<PageTitle, List<TemplateElement>> templatesByTitle =
        analysis.getCached(CACHED_TEMPLATES_BY_TITLE);
    final List<E> identifiers = new ArrayList<>();
    for (final IdentifierTemplate identifierTemplate : identifierTemplates) {
      for (final TemplateElement template :
          templatesByTitle.getOrDefault(identifierTemplate.title(), List.of())) {
        identifierTemplate
            .parameters()
            .forEach(parameter -> identifiers.addAll(templateScanner.apply(template, parameter)));
      }
    }
    return identifiers;
  }

  private static <E extends IdentifierElement> List<E> scanParameters(
      final PageAnalysis analysis,
      final List<E> templateIdentifiers,
      final Function<TemplateElement, List<E>> parameterScanner) {
    final List<E> identifiers = new ArrayList<>(templateIdentifiers);
    final Set<Integer> identifierBegins = new HashSet<>();
    templateIdentifiers.forEach(identifier -> identifierBegins.add(identifier.begin()));
    for (final TemplateElement template : analysis.getTemplates()) {
      for (final E identifier : parameterScanner.apply(template)) {
        if (identifierBegins.add(identifier.begin())) {
          identifiers.add(identifier);
        }
      }
    }
    return identifiers;
  }
}
