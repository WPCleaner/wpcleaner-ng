package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a545;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;

record TemplateArguments(
    List<IdentifierTemplateParameter> parameters, Map<String, DeprecatedParameter> deprecated) {

  TemplateArguments {
    parameters = List.copyOf(parameters);
    deprecated = Map.copyOf(deprecated);
  }

  IdentifierTemplateParameter get(final int index) {
    return parameters.get(index);
  }

  String explanationAt(final int index) {
    return deprecatedAt(index).map(DeprecatedParameter::explanation).orElse("");
  }

  Optional<ParameterTarget> targetAt(final int index) {
    return deprecatedAt(index)
        .flatMap(parameter -> parameter.targetFor(get(index).parameter().value().strip()));
  }

  boolean isShiftingUnnamedParameters(final int index) {
    return get(index).parameter().name() == null
        && parameters.subList(index + 1, parameters.size()).stream()
            .anyMatch(parameter -> parameter.parameter().name() == null);
  }

  boolean isDefinedElsewhere(final String name, final int index) {
    return IntStream.range(0, parameters.size())
        .filter(other -> other != index)
        .anyMatch(
            other ->
                get(other).name().equals(name)
                    || targetAt(other).filter(target -> target.name().equals(name)).isPresent());
  }

  private Optional<DeprecatedParameter> deprecatedAt(final int index) {
    return Optional.ofNullable(deprecated.get(get(index).name()));
  }

  Optional<String> valueOf(final String name) {
    return parameters.stream()
        .filter(parameter -> parameter.name().equals(name))
        .map(parameter -> parameter.parameter().value().strip())
        .reduce((_, last) -> last);
  }
}
