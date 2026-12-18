package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a524;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.TemplateGroups;
import org.wpcleaner.lib.check.configuration.TemplateParameterValues;

record DuplicateConfiguration(
    List<TemplateParameterValues> identical, List<TemplateParameterValues> ignored) {

  private static final String PARAMETER_IDENTICAL = "identical";
  private static final String PARAMETER_IGNORE = "ignore";
  private static final String FIELD_VALUES = "values";
  private static final Pattern PARAMETER_NAMES_SEPARATOR = Pattern.compile(",");

  DuplicateConfiguration {
    identical = List.copyOf(identical);
    ignored = List.copyOf(ignored);
  }

  static DuplicateConfiguration of(
      final CheckAlgorithmConfiguration configuration,
      final WPCleanerConfiguration wpcleanerConfiguration) {
    final TemplateGroups groups =
        TemplateGroups.of(wpcleanerConfiguration.getLines(WPCleanerParameter.TEMPLATE_GROUPS));
    return new DuplicateConfiguration(
        getTemplateParameterValues(configuration, PARAMETER_IDENTICAL, groups),
        getTemplateParameterValues(configuration, PARAMETER_IGNORE, groups));
  }

  private static List<TemplateParameterValues> getTemplateParameterValues(
      final CheckAlgorithmConfiguration configuration,
      final String name,
      final TemplateGroups groups) {
    return configuration.getTemplateParameterValues(name, FIELD_VALUES, groups).stream()
        .flatMap(DuplicateConfiguration::splitParameterNames)
        .toList();
  }

  private static Stream<TemplateParameterValues> splitParameterNames(
      final TemplateParameterValues values) {
    return Arrays.stream(PARAMETER_NAMES_SEPARATOR.split(values.parameter()))
        .map(String::trim)
        .filter(parameter -> !parameter.isEmpty())
        .map(
            parameter ->
                new TemplateParameterValues(values.template(), parameter, values.values()));
  }

  DuplicateRules rules(final PageAnalysis analysis) {
    return new DuplicateRules(toRules(analysis, identical), toRules(analysis, ignored));
  }

  private static List<ValueRule> toRules(
      final PageAnalysis analysis, final List<TemplateParameterValues> values) {
    return values.stream()
        .flatMap(
            value ->
                analysis.normalizeTitle(value.template(), CommonNamespaces.TEMPLATE.id).stream()
                    .map(
                        title ->
                            new ValueRule(title, value.parameter(), Set.copyOf(value.values()))))
        .toList();
  }
}
