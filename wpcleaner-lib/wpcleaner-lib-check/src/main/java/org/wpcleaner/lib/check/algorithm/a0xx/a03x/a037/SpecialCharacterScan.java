package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a037;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.algorithm.SpecialCharacters;

record SpecialCharacterScan(boolean found, boolean replaceable) {

  static SpecialCharacterScan of(final String value, final WikiDefinition wiki) {
    final List<Character> specialCharacters =
        value
            .chars()
            .mapToObj(character -> (char) character)
            .filter(character -> !SpecialCharacters.isAuthorized(character, wiki))
            .toList();
    return new SpecialCharacterScan(
        !specialCharacters.isEmpty(),
        specialCharacters.stream()
            .allMatch(
                character ->
                    isReplaceable(SpecialCharacters.findReplacement(character, wiki), wiki)));
  }

  private static boolean isReplaceable(
      final Optional<String> replacement, final WikiDefinition wiki) {
    return replacement
        .filter(
            text ->
                text.chars()
                    .allMatch(character -> SpecialCharacters.isAuthorized((char) character, wiki)))
        .isPresent();
  }
}
