package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a546;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

record CategorizingTemplates(Map<PageTitle, List<CategorizingCondition>> conditions) {

  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String FIELD_TEMPLATE = "template";
  private static final String FIELD_PARAMETERS = "parameters";
  private static final String FIELD_VALUES = "values";
  private static final List<String> FIELDS =
      List.of(FIELD_TEMPLATE, FIELD_PARAMETERS, FIELD_VALUES);

  CategorizingTemplates {
    conditions = Map.copyOf(conditions);
  }

  static CategorizingTemplates of(
      final CheckAlgorithmConfiguration configuration, final PageTitleNormalizer titleNormalizer) {
    return new CategorizingTemplates(
        configuration.getFieldLists(PARAMETER_TEMPLATES, FIELDS).stream()
            .flatMap(
                row ->
                    row.getOrDefault(FIELD_TEMPLATE, List.of()).stream()
                        .flatMap(name -> titleNormalizer.normalizeTemplateTitle(name).stream())
                        .map(title -> Map.entry(title, createCondition(row))))
            .collect(
                Collectors.groupingBy(
                    Map.Entry::getKey,
                    Collectors.mapping(Map.Entry::getValue, Collectors.toList()))));
  }

  private static CategorizingCondition createCondition(final Map<String, List<String>> row) {
    return CategorizingCondition.of(
        row.getOrDefault(FIELD_PARAMETERS, List.of()), row.getOrDefault(FIELD_VALUES, List.of()));
  }

  boolean isCategorizing(final TemplateElement template) {
    return conditions.getOrDefault(template.title(), List.of()).stream()
        .anyMatch(condition -> condition.isMetBy(template));
  }
}
