package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;

public record IdentifierTemplateParameter(String name, TemplateParameter parameter) {

  public static List<IdentifierTemplateParameter> of(final TemplateElement template) {
    final List<IdentifierTemplateParameter> parameters = new ArrayList<>();
    int position = 0;
    for (final TemplateParameter parameter : template.parameters()) {
      final String parameterName = parameter.name();
      if (parameterName == null) {
        position++;
      }
      parameters.add(
          new IdentifierTemplateParameter(
              parameterName == null ? Integer.toString(position) : parameterName, parameter));
    }
    return List.copyOf(parameters);
  }

  public static Optional<String> findValue(final TemplateElement template, final String name) {
    return of(template).stream()
        .filter(parameter -> parameter.name().equals(name))
        .map(parameter -> parameter.parameter().value())
        .findFirst();
  }

  public int valueBegin(final String text) {
    int index = parameter.end() - parameter.value().length();
    while (index < parameter.end() && Character.isWhitespace(text.charAt(index))) {
      index++;
    }
    return index;
  }
}
