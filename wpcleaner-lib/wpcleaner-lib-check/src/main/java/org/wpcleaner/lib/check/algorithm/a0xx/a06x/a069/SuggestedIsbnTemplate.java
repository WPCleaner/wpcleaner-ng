package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.api.repository.configuration.ConfigurationCache;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;

record SuggestedIsbnTemplate(String name, String parameter) {

  private static final int FIELD_SUGGESTED = 2;
  private static final String PARAMETER_SEPARATOR = ",";
  private static final ConfigurationCache<List<SuggestedIsbnTemplate>> SUGGESTED_TEMPLATES =
      new ConfigurationCache<>();

  static List<SuggestedIsbnTemplate> of(final WPCleanerConfiguration configuration) {
    return SUGGESTED_TEMPLATES.get(List.of(configuration), () -> parse(configuration));
  }

  private static List<SuggestedIsbnTemplate> parse(final WPCleanerConfiguration configuration) {
    return configuration.getLines(WPCleanerParameter.ISBN_TEMPLATES).stream()
        .map(ConfigurationParser::splitLine)
        .filter(fields -> fields.size() > FIELD_SUGGESTED)
        .filter(fields -> Boolean.parseBoolean(fields.get(FIELD_SUGGESTED)))
        .map(
            fields ->
                new SuggestedIsbnTemplate(
                    fields.getFirst(), fields.get(1).split(PARAMETER_SEPARATOR, -1)[0]))
        .toList();
  }

  String build(final String value) {
    return TemplateBuilder.from(name).withParameter(parameter, value).build();
  }
}
