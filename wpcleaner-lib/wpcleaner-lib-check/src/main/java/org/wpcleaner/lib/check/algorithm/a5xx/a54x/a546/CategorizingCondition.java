package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a546;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;

record CategorizingCondition(Set<String> parameters, Set<String> values) {

  private static final String ANY_PARAMETER = "*";

  CategorizingCondition {
    parameters = Set.copyOf(parameters);
    values = Set.copyOf(values);
  }

  static CategorizingCondition of(final List<String> parameters, final List<String> values) {
    return new CategorizingCondition(withoutBlanks(parameters), withoutBlanks(values));
  }

  private static Set<String> withoutBlanks(final List<String> elements) {
    return elements.stream()
        .map(String::strip)
        .filter(element -> !element.isEmpty())
        .collect(Collectors.toSet());
  }

  boolean isMetBy(final TemplateElement template) {
    return parameters.isEmpty()
        || IdentifierTemplateParameter.of(template).stream().anyMatch(this::isMetBy);
  }

  private boolean isMetBy(final IdentifierTemplateParameter parameter) {
    final boolean valueExpected = values.contains(parameter.parameter().value().strip());
    return (parameters.contains(ANY_PARAMETER) && valueExpected)
        || (parameters.contains(parameter.name()) && (values.isEmpty() || valueExpected));
  }
}
