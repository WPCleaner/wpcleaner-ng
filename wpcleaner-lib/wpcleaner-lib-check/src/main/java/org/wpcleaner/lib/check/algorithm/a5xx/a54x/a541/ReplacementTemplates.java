package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

record ReplacementTemplates(
    List<ReplacementTemplate> center,
    List<ReplacementTemplate> strike,
    List<ReplacementTemplate> tt) {

  private static final String PARAMETER_CENTER_TEMPLATES = "center_templates";
  private static final String PARAMETER_STRIKE_TEMPLATES = "strike_templates";
  private static final String PARAMETER_TT_TEMPLATES = "tt_templates";

  ReplacementTemplates {
    center = List.copyOf(center);
    strike = List.copyOf(strike);
    tt = List.copyOf(tt);
  }

  static ReplacementTemplates of(final CheckAlgorithmConfiguration configuration) {
    return new ReplacementTemplates(
        read(configuration, PARAMETER_CENTER_TEMPLATES),
        read(configuration, PARAMETER_STRIKE_TEMPLATES),
        read(configuration, PARAMETER_TT_TEMPLATES));
  }

  private static List<ReplacementTemplate> read(
      final CheckAlgorithmConfiguration configuration, final String name) {
    return configuration
        .getTemplateDefinitions(
            name,
            List.of(
                ReplacementTemplate.FIELD_PARAMETER,
                ReplacementTemplate.FIELD_AUTOMATIC,
                ReplacementTemplate.FIELD_EXPLANATION))
        .stream()
        .map(ReplacementTemplate::of)
        .toList();
  }
}
