package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.function.Function;

public record TextInput(
    String label,
    String question,
    Function<String, String> replacementFunction,
    String unauthorizedCharacters,
    String defaultValue)
    implements Suggestion {

  public TextInput {
    if (!isAuthorized(defaultValue, unauthorizedCharacters)) {
      defaultValue = "";
    }
  }

  public TextInput(
      final String label,
      final String question,
      final String prefix,
      final String suffix,
      final String unauthorizedCharacters,
      final String defaultValue) {
    this(
        label, question, new SurroundingText(prefix, suffix), unauthorizedCharacters, defaultValue);
  }

  public TextInput(
      final String label,
      final String question,
      final String prefix,
      final String suffix,
      final String unauthorizedCharacters) {
    this(label, question, prefix, suffix, unauthorizedCharacters, "");
  }

  public String replacement(final String value) {
    return replacementFunction.apply(value);
  }

  public boolean isAuthorized(final String value) {
    return isAuthorized(value, unauthorizedCharacters);
  }

  private static boolean isAuthorized(final String value, final String unauthorizedCharacters) {
    return !value.isBlank()
        && value.chars().noneMatch(character -> unauthorizedCharacters.indexOf(character) >= 0);
  }

  private record SurroundingText(String prefix, String suffix) implements Function<String, String> {

    @Override
    public String apply(final String value) {
      return prefix + value + suffix;
    }
  }
}
