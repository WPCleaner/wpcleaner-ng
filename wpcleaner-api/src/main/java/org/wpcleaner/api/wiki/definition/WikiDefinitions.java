package org.wpcleaner.api.wiki.definition;

/*
 * SPDX-FileCopyrightText: © 2024 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public interface WikiDefinitions {

  default Set<WikiDefinition> getDefinitions() {
    return Arrays.stream(getClass().getDeclaredFields())
        .filter(field -> Modifier.isStatic(field.getModifiers()))
        .flatMap(field -> getStaticValue(field).stream())
        .filter(WikiDefinition.class::isInstance)
        .map(WikiDefinition.class::cast)
        .collect(Collectors.toUnmodifiableSet());
  }

  private static Optional<Object> getStaticValue(final Field field) {
    try {
      return Optional.ofNullable(field.get(null));
    } catch (final IllegalAccessException _) {
      return Optional.empty();
    }
  }
}
