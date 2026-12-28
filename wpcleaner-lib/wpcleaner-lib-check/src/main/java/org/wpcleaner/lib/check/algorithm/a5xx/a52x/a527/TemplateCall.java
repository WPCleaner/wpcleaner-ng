package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a527;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;

record TemplateCall(PageTitle title, Map<String, String> parameters) {

  TemplateCall {
    parameters = Map.copyOf(parameters);
  }

  static Optional<TemplateCall> of(final TemplateElement template) {
    final Map<String, String> parameters = new HashMap<>();
    for (final IdentifierTemplateParameter parameter : IdentifierTemplateParameter.of(template)) {
      if (parameters.putIfAbsent(parameter.name(), renderedValue(parameter)) != null) {
        return Optional.empty();
      }
    }
    return Optional.of(new TemplateCall(template.title(), parameters));
  }

  private static String renderedValue(final IdentifierTemplateParameter parameter) {
    final String value = parameter.parameter().value();
    return parameter.parameter().name() == null ? value : value.strip();
  }
}
