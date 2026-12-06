package org.wpcleaner.lib.check.algorithm.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.lib.check.Replacement;

public final class SeveralValues {

  private static final String PARAMETER_SEPARATOR = " |";
  private static final char EQUAL = '=';

  private SeveralValues() {}

  static Optional<Replacement> suggest(final IsbnElement isbn, final List<String> values) {
    return suggest(isbn.template(), isbn.begin(), values);
  }

  public static Optional<Replacement> suggest(
      final @Nullable TemplateElement template, final int begin, final List<String> values) {
    if (template == null) {
      return Optional.empty();
    }
    final Optional<String> parameterName =
        IsbnValues.findParameter(template, begin)
            .map(TemplateParameter::name)
            .map(String::trim)
            .filter(name -> !name.isEmpty());
    if (parameterName.isEmpty()) {
      return Optional.empty();
    }
    final String name = parameterName.get();
    int nameEnd = name.length();
    while (nameEnd > 0 && Character.isDigit(name.charAt(nameEnd - 1))) {
      nameEnd--;
    }
    final String baseName = name.substring(0, nameEnd);
    int number = nameEnd < name.length() ? Integer.parseInt(name.substring(nameEnd)) + 1 : 2;
    final StringBuilder replacement = new StringBuilder(values.getFirst());
    for (final String value : values.subList(1, values.size())) {
      while (hasParameter(template, baseName + number)) {
        number++;
      }
      replacement
          .append(PARAMETER_SEPARATOR)
          .append(baseName)
          .append(number)
          .append(EQUAL)
          .append(value);
      number++;
    }
    return Optional.of(new Replacement(replacement.toString(), false));
  }

  private static boolean hasParameter(final TemplateElement template, final String name) {
    return template.parameters().stream()
        .anyMatch(
            parameter -> name.equals(Objects.requireNonNullElse(parameter.name(), "").trim()));
  }
}
