package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a504;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.comment.CommentBuilder;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

record TemplateConfiguration(
    String templateName, String parameterName, boolean automatic, Optional<String> commentBefore) {

  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String FIELD_PARAMETER = "param";
  private static final String FIELD_AUTOMATIC = "automatic";
  private static final String FIELD_COMMENT = "comment";

  static List<TemplateConfiguration> of(final CheckAlgorithmConfiguration configuration) {
    return configuration
        .getTemplateDefinitions(
            PARAMETER_TEMPLATES, List.of(FIELD_PARAMETER, FIELD_AUTOMATIC, FIELD_COMMENT))
        .stream()
        .flatMap(definition -> of(definition).stream())
        .toList();
  }

  private static Optional<TemplateConfiguration> of(final TemplateDefinition definition) {
    return definition
        .parameter(FIELD_PARAMETER)
        .map(
            parameterName ->
                new TemplateConfiguration(
                    definition.template(),
                    parameterName,
                    definition.parameter(FIELD_AUTOMATIC).map(Boolean::parseBoolean).orElse(false),
                    definition.parameter(FIELD_COMMENT)));
  }

  Replacement toReplacement(final String titleWithoutReferences, final String references) {
    final String commentedReferences =
        commentBefore
            .map(comment -> CommentBuilder.from(comment).build() + " " + references)
            .orElse(references);
    final String template =
        TemplateBuilder.from(templateName)
            .withParameter(parameterName, commentedReferences)
            .build();
    return new Replacement(titleWithoutReferences + "\n" + template, automatic);
  }
}
