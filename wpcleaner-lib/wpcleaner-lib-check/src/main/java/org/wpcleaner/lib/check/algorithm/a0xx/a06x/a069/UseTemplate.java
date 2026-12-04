package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

record UseTemplate(String template, boolean parenthesis, boolean small) {

  private static final String PARAMETER_USE_TEMPLATE = "use_template";
  private static final String FIELD_TEMPLATE = "template";
  private static final String FIELD_PARENTHESIS = "parenthesis";
  private static final String FIELD_SMALL = "small";

  static List<UseTemplate> of(final CheckAlgorithmConfiguration configuration) {
    return configuration
        .getFieldValues(
            PARAMETER_USE_TEMPLATE, List.of(FIELD_TEMPLATE, FIELD_PARENTHESIS, FIELD_SMALL))
        .stream()
        .filter(fields -> !fields.getOrDefault(FIELD_TEMPLATE, "").isBlank())
        .map(UseTemplate::of)
        .toList();
  }

  private static UseTemplate of(final Map<String, String> fields) {
    return new UseTemplate(
        fields.getOrDefault(FIELD_TEMPLATE, "").trim(),
        Boolean.parseBoolean(fields.get(FIELD_PARENTHESIS)),
        Boolean.parseBoolean(fields.get(FIELD_SMALL)));
  }
}
