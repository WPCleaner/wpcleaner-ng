package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a037;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.lib.check.algorithm.sortkey.CharacterReplacement;
import org.wpcleaner.lib.check.algorithm.sortkey.SortKeyReplacements;

record SpecialCharacterScan(boolean found, boolean replaceable) {

  static SpecialCharacterScan of(final String value, final SortKeyReplacements replacements) {
    final List<Character> specialCharacters =
        value
            .chars()
            .mapToObj(character -> (char) character)
            .filter(character -> !replacements.isAuthorized(character))
            .toList();
    return new SpecialCharacterScan(
        !specialCharacters.isEmpty(),
        specialCharacters.stream()
            .allMatch(
                character -> isReplaceable(replacements.findReplacement(character), replacements)));
  }

  private static boolean isReplaceable(
      final Optional<CharacterReplacement> replacement, final SortKeyReplacements replacements) {
    return replacement
        .filter(
            characterReplacement ->
                characterReplacement
                    .text()
                    .chars()
                    .allMatch(character -> replacements.isAuthorized((char) character)))
        .isPresent();
  }
}
