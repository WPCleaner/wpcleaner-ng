package org.wpcleaner.lib.check.algorithm.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

public record AnchorTemplate(String template, String parameter, boolean automatic) {

  private static final String PARAMETER_ANCHOR_TEMPLATES = "anchor_templates";
  private static final String FIELD_PARAMETER = "parameter";
  private static final String FIELD_AUTOMATIC = "automatic";
  private static final String DEFAULT_PARAMETER = "1";
  private static final int AUTOMATIC_FIELD_INDEX = 2;

  public static List<AnchorTemplate> read(
      final CheckAlgorithmConfiguration configuration,
      final WPCleanerConfiguration wpcleanerConfiguration) {
    final List<AnchorTemplate> templates =
        configuration
            .getTemplateDefinitions(
                PARAMETER_ANCHOR_TEMPLATES, List.of(FIELD_PARAMETER, FIELD_AUTOMATIC))
            .stream()
            .map(
                definition ->
                    new AnchorTemplate(
                        definition.template(),
                        definition.parameters().getOrDefault(FIELD_PARAMETER, DEFAULT_PARAMETER),
                        Boolean.parseBoolean(
                            definition.parameters().getOrDefault(FIELD_AUTOMATIC, ""))))
            .toList();
    if (!templates.isEmpty()) {
      return templates;
    }
    return wpcleanerConfiguration.getLines(WPCleanerParameter.ANCHOR_TEMPLATES).stream()
        .map(ConfigurationParser::splitLine)
        .filter(line -> !line.getFirst().isBlank())
        .map(AnchorTemplate::of)
        .toList();
  }

  private static AnchorTemplate of(final List<String> line) {
    return new AnchorTemplate(
        line.getFirst().trim(),
        line.size() > 1 && !line.get(1).isBlank() ? line.get(1).trim() : DEFAULT_PARAMETER,
        line.size() > AUTOMATIC_FIELD_INDEX
            && Boolean.parseBoolean(line.get(AUTOMATIC_FIELD_INDEX).trim()));
  }

  public String build(final String identifier) {
    return TemplateBuilder.from(template).withParameter(parameter, identifier).build();
  }
}
