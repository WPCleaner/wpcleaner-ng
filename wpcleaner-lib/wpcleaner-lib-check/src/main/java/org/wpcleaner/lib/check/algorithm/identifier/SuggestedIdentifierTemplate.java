package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.api.repository.configuration.ConfigurationCache;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;

public record SuggestedIdentifierTemplate(String name, String parameter) {

  private static final int FIELD_SUGGESTED = 2;
  private static final String PARAMETER_SEPARATOR = ",";
  private static final Map<
          WPCleanerParameter, ConfigurationCache<List<SuggestedIdentifierTemplate>>>
      SUGGESTED_TEMPLATES = new ConcurrentHashMap<>();

  public static List<SuggestedIdentifierTemplate> of(
      final WPCleanerConfiguration configuration, final WPCleanerParameter templates) {
    return SUGGESTED_TEMPLATES
        .computeIfAbsent(templates, parameter -> new ConfigurationCache<>())
        .get(List.of(configuration), () -> parse(configuration, templates));
  }

  private static List<SuggestedIdentifierTemplate> parse(
      final WPCleanerConfiguration configuration, final WPCleanerParameter templates) {
    return configuration.getLines(templates).stream()
        .map(ConfigurationParser::splitLine)
        .filter(fields -> fields.size() > FIELD_SUGGESTED)
        .filter(fields -> Boolean.parseBoolean(fields.get(FIELD_SUGGESTED)))
        .map(
            fields ->
                new SuggestedIdentifierTemplate(
                    fields.getFirst(), fields.get(1).split(PARAMETER_SEPARATOR, -1)[0]))
        .toList();
  }

  public String build(final String value) {
    return TemplateBuilder.from(name).withParameter(parameter, value).build();
  }
}
