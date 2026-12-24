package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a545;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.Map;
import java.util.Optional;

record DeprecatedParameter(
    String explanation, String newName, Map<String, ParameterTarget> valueTargets) {

  DeprecatedParameter {
    valueTargets = Map.copyOf(valueTargets);
  }

  Optional<ParameterTarget> targetFor(final String value) {
    if (!newName.isEmpty()) {
      return Optional.of(new ParameterTarget(newName, value));
    }
    return Optional.ofNullable(valueTargets.get(value));
  }
}
