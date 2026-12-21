package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a528;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateScanner;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

final class PmidParameterValues {

  private static final String PMID_PARAMETER = "pmid";

  private final List<PmidValue> values;

  PmidParameterValues(final PageAnalysis analysis, final WPCleanerConfiguration configuration) {
    final String text = analysis.getText();
    this.values =
        IdentifierTemplates.scan(
            analysis,
            new IdentifierTemplateScanner<>(
                PMID_PARAMETER,
                IgnoredIdentifierTemplate.of(
                    analysis, configuration, WPCleanerParameter.PMID_IGNORE_TEMPLATES),
                (template, parameter, kind) -> Optional.of(toValue(text, template, parameter))),
            configuration.getLines(WPCleanerParameter.PMID_TEMPLATES),
            List.of());
  }

  boolean contains(final int index) {
    return values.stream().anyMatch(value -> value.begin() <= index && index < value.end());
  }

  private static PmidValue toValue(
      final String text,
      final TemplateElement template,
      final IdentifierTemplateParameter parameter) {
    final int begin = parameter.valueBegin(text);
    final String value = parameter.parameter().value().trim();
    return new PmidValue(begin, begin + value.length(), value, template);
  }

  private record PmidValue(int begin, int end, String value, TemplateElement template)
      implements IdentifierElement {}
}
