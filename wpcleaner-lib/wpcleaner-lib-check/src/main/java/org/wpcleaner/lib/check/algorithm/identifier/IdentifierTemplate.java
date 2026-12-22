package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;

public record IdentifierTemplate(PageTitle title, List<String> parameters) {

  private static final String DEFAULT_PARAMETER = "1";
  private static final String PARAMETER_SEPARATOR = ",";

  public IdentifierTemplate {
    parameters = List.copyOf(parameters);
  }

  public static List<IdentifierTemplate> of(
      final List<String> lines, final PageTitleNormalizer titleNormalizer) {
    return parse(lines, titleNormalizer, IdentifierTemplate::findParameters);
  }

  public static List<IdentifierTemplate> ofHelpNeeded(
      final List<String> lines, final PageTitleNormalizer titleNormalizer) {
    return parse(lines, titleNormalizer, IdentifierTemplate::findHelpNeededParameter);
  }

  private static List<IdentifierTemplate> parse(
      final List<String> lines,
      final PageTitleNormalizer titleNormalizer,
      final Function<List<String>, List<String>> parametersParser) {
    return lines.stream()
        .map(ConfigurationParser::splitLine)
        .flatMap(
            fields ->
                titleNormalizer.normalizeTemplateTitle(fields.getFirst()).stream()
                    .map(title -> new IdentifierTemplate(title, parametersParser.apply(fields))))
        .toList();
  }

  private static List<String> findParameters(final List<String> fields) {
    return fields.size() > 1
        ? Arrays.stream(fields.get(1).split(PARAMETER_SEPARATOR))
            .filter(parameter -> !parameter.isEmpty())
            .toList()
        : List.of(DEFAULT_PARAMETER);
  }

  private static List<String> findHelpNeededParameter(final List<String> fields) {
    return List.of(
        fields.size() > 1 && !fields.get(1).isEmpty() ? fields.get(1) : DEFAULT_PARAMETER);
  }
}
