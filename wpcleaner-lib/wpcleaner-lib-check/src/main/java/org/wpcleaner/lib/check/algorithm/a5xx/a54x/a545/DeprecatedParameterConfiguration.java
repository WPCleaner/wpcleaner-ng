package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a545;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.TemplateGroups;

record DeprecatedParameterConfiguration(
    CheckAlgorithmConfiguration configuration, TemplateGroups groups) {

  private static final String PARAMETER_TEMPLATE_GROUPS = "template_groups";
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String PARAMETER_REPLACE_PARAMETERS = "replace_parameters";
  private static final String PARAMETER_REPLACE_VALUES = "replace_values";
  private static final String FIELD_TEMPLATE = "template";
  private static final String FIELD_GROUP = "group";
  private static final String FIELD_PARAMETERS = "parameters";
  private static final String FIELD_EXPLANATION = "explanation";
  private static final String FIELD_VALUE = "value";
  private static final String FIELD_NEW_NAME = "new_name";
  private static final String FIELD_NEW_VALUE = "new_value";
  private static final Pattern PARAMETER_NAMES_SEPARATOR = Pattern.compile(",");

  static DeprecatedParameterConfiguration of(
      final CheckAlgorithmConfiguration configuration,
      final WPCleanerConfiguration wpcleanerConfiguration) {
    return new DeprecatedParameterConfiguration(
        configuration,
        configuration.getTemplateGroups(PARAMETER_TEMPLATE_GROUPS, wpcleanerConfiguration));
  }

  DeprecatedParameters deprecatedParameters(final PageTitleNormalizer titleNormalizer) {
    final Map<ParameterKey, String> explanations = explanations(titleNormalizer);
    final Map<ParameterKey, String> newNames = newNames(titleNormalizer);
    final Map<ParameterKey, Map<String, ParameterTarget>> valueTargets =
        valueTargets(titleNormalizer);
    final Map<PageTitle, Map<String, DeprecatedParameter>> templates = new LinkedHashMap<>();
    explanations.forEach(
        (key, explanation) ->
            templates
                .computeIfAbsent(key.template(), _ -> new LinkedHashMap<>())
                .put(
                    key.parameter(),
                    new DeprecatedParameter(
                        explanation,
                        newNames.getOrDefault(key, ""),
                        valueTargets.getOrDefault(key, Map.of()))));
    return new DeprecatedParameters(templates);
  }

  private Map<ParameterKey, String> explanations(final PageTitleNormalizer titleNormalizer) {
    final Map<ParameterKey, String> explanations = new LinkedHashMap<>();
    rows(PARAMETER_TEMPLATES, FIELD_EXPLANATION)
        .forEach(
            row ->
                keys(titleNormalizer, row)
                    .forEach(
                        key ->
                            explanations.merge(
                                key,
                                value(row, FIELD_EXPLANATION),
                                (first, second) -> first.isEmpty() ? second : first)));
    return explanations;
  }

  private Map<ParameterKey, String> newNames(final PageTitleNormalizer titleNormalizer) {
    final Map<ParameterKey, String> newNames = new LinkedHashMap<>();
    rows(PARAMETER_REPLACE_PARAMETERS, FIELD_NEW_NAME)
        .filter(row -> !value(row, FIELD_NEW_NAME).isEmpty())
        .forEach(
            row ->
                keys(titleNormalizer, row)
                    .forEach(key -> newNames.putIfAbsent(key, value(row, FIELD_NEW_NAME))));
    return newNames;
  }

  private Map<ParameterKey, Map<String, ParameterTarget>> valueTargets(
      final PageTitleNormalizer titleNormalizer) {
    final Map<ParameterKey, Map<String, ParameterTarget>> valueTargets = new LinkedHashMap<>();
    rows(PARAMETER_REPLACE_VALUES, FIELD_VALUE, FIELD_NEW_NAME, FIELD_NEW_VALUE)
        .filter(row -> row.containsKey(FIELD_VALUE) && !value(row, FIELD_NEW_NAME).isEmpty())
        .forEach(
            row ->
                keys(titleNormalizer, row)
                    .forEach(
                        key ->
                            valueTargets
                                .computeIfAbsent(key, _ -> new LinkedHashMap<>())
                                .putIfAbsent(
                                    value(row, FIELD_VALUE),
                                    new ParameterTarget(
                                        value(row, FIELD_NEW_NAME), value(row, FIELD_NEW_VALUE)))));
    return valueTargets;
  }

  private Stream<Map<String, List<String>>> rows(final String name, final String... valueFields) {
    final List<String> fields =
        Stream.of(
                Stream.of(FIELD_TEMPLATE, FIELD_PARAMETERS),
                Arrays.stream(valueFields),
                Stream.of(FIELD_GROUP))
            .flatMap(stream -> stream)
            .toList();
    return configuration.getFieldLists(name, fields).stream();
  }

  private Stream<ParameterKey> keys(
      final PageTitleNormalizer titleNormalizer, final Map<String, List<String>> row) {
    final List<String> parameterNames =
        row.getOrDefault(FIELD_PARAMETERS, List.of()).stream()
            .flatMap(PARAMETER_NAMES_SEPARATOR::splitAsStream)
            .map(String::trim)
            .filter(name -> !name.isEmpty())
            .toList();
    return Stream.concat(
            row.getOrDefault(FIELD_TEMPLATE, List.of()).stream()
                .flatMap(names -> groups.getTemplateNames(names).stream()),
            row.getOrDefault(FIELD_GROUP, List.of()).stream()
                .flatMap(group -> groups.getGroupTemplateNames(group).stream()))
        .flatMap(template -> titleNormalizer.normalizeTemplateTitle(template).stream())
        .flatMap(title -> parameterNames.stream().map(name -> new ParameterKey(title, name)));
  }

  private static String value(final Map<String, List<String>> row, final String field) {
    return row.getOrDefault(field, List.of()).stream().findFirst().map(String::trim).orElse("");
  }

  private record ParameterKey(PageTitle template, String parameter) {}
}
