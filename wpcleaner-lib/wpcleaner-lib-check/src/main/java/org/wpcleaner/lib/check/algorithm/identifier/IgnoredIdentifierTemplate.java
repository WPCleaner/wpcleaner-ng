package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;

public record IgnoredIdentifierTemplate(
    PageTitle title,
    @Nullable String parameterName,
    @Nullable String parameterValue,
    @Nullable String ignoredParameter) {

  private static final int PARAMETER_NAME = 1;
  private static final int PARAMETER_VALUE = 2;
  private static final int IGNORED_PARAMETER = 3;

  public static List<IgnoredIdentifierTemplate> of(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final WPCleanerParameter parameter) {
    return configuration.getLines(parameter).stream()
        .map(ConfigurationParser::splitLine)
        .flatMap(line -> of(analysis, line).stream())
        .toList();
  }

  public static List<IgnoredIdentifierTemplate> ofIncorrect(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final WPCleanerParameter parameter) {
    return configuration.getLines(parameter).stream()
        .map(ConfigurationParser::splitLine)
        .flatMap(line -> ofIncorrect(analysis, line).stream())
        .toList();
  }

  public static Optional<IgnoredIdentifierTemplate> of(
      final PageAnalysis analysis, final List<String> line) {
    return analysis
        .normalizeTitle(line.getFirst(), CommonNamespaces.TEMPLATE.id)
        .map(
            title ->
                new IgnoredIdentifierTemplate(
                    title,
                    field(line, PARAMETER_NAME),
                    field(line, PARAMETER_VALUE),
                    field(line, IGNORED_PARAMETER)));
  }

  public static Optional<IgnoredIdentifierTemplate> ofIncorrect(
      final PageAnalysis analysis, final List<String> line) {
    final String ignoredParameter = field(line, PARAMETER_NAME);
    if (ignoredParameter == null) {
      return Optional.empty();
    }
    return analysis
        .normalizeTitle(line.getFirst(), CommonNamespaces.TEMPLATE.id)
        .map(title -> new IgnoredIdentifierTemplate(title, null, null, ignoredParameter));
  }

  public boolean ignoresTemplate(final TemplateElement template) {
    return ignoredParameter == null && template.title().equals(title) && hasCondition(template);
  }

  public boolean ignoresParameter(final TemplateElement template, final String name) {
    if (ignoredParameter == null) {
      return ignoresTemplate(template);
    }
    return ignoredParameter.equals(name)
        && template.title().equals(title)
        && hasCondition(template);
  }

  private boolean hasCondition(final TemplateElement template) {
    if (parameterName == null) {
      return true;
    }
    final Optional<String> value = IdentifierTemplateParameter.findValue(template, parameterName);
    return parameterValue == null
        ? value.isPresent()
        : value.filter(text -> text.trim().equals(parameterValue)).isPresent();
  }

  private static @Nullable String field(final List<String> line, final int index) {
    if (line.size() <= index) {
      return null;
    }
    final String field = line.get(index).trim();
    return field.isEmpty() ? null : field;
  }
}
