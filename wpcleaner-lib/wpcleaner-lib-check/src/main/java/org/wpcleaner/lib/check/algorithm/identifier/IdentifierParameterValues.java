package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;

public final class IdentifierParameterValues {

  private final List<ParameterValue> values;

  public IdentifierParameterValues(
      final PageAnalysis analysis,
      final String parameterName,
      final List<IgnoredIdentifierTemplate> ignoredTemplates,
      final List<IdentifierTemplate> templates) {
    final String text = analysis.getText();
    this.values =
        IdentifierTemplates.scan(
            analysis,
            new IdentifierTemplateScanner<>(
                parameterName,
                ignoredTemplates,
                (template, parameter, kind) -> Optional.of(toValue(text, template, parameter))),
            templates,
            List.of());
  }

  public boolean contains(final int index) {
    return values.stream().anyMatch(value -> value.begin() <= index && index < value.end());
  }

  private static ParameterValue toValue(
      final String text,
      final TemplateElement template,
      final IdentifierTemplateParameter parameter) {
    final int begin = parameter.valueBegin(text);
    final String value = parameter.parameter().value().trim();
    return new ParameterValue(begin, begin + value.length(), value, template);
  }

  private record ParameterValue(int begin, int end, String value, TemplateElement template)
      implements IdentifierElement {}
}
