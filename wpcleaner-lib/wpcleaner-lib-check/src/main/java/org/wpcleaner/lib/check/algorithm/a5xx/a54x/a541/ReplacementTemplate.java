package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

record ReplacementTemplate(
    String template, String parameter, boolean automatic, String explanation) {

  static final String FIELD_PARAMETER = "parameter";
  static final String FIELD_AUTOMATIC = "automatic";
  static final String FIELD_EXPLANATION = "explanation";
  private static final String DEFAULT_PARAMETER = "1";
  private static final String ELIDED_CONTENT = "...";

  static ReplacementTemplate of(final TemplateDefinition definition) {
    return new ReplacementTemplate(
        definition.template(),
        definition.parameter(FIELD_PARAMETER).orElse(DEFAULT_PARAMETER),
        definition.parameter(FIELD_AUTOMATIC).map(Boolean::parseBoolean).orElse(false),
        definition.parameter(FIELD_EXPLANATION).orElse(""));
  }

  Replacement replacement(final String content, final boolean safe) {
    final String example = build(ELIDED_CONTENT);
    return new Replacement(
        build(content),
        explanation.isEmpty() ? example : example + " (" + explanation + ")",
        automatic && safe);
  }

  private String build(final String content) {
    return TemplateBuilder.from(template).withParameter(parameter, content).build();
  }
}
