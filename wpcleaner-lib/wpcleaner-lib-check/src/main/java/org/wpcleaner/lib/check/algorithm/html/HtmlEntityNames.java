package org.wpcleaner.lib.check.algorithm.html;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public record HtmlEntityNames(Map<String, HtmlCharacter> charactersByName, int longestName) {

  public static HtmlEntityNames of(final Collection<HtmlCharacter> characters) {
    final Map<String, HtmlCharacter> charactersByName = new HashMap<>();
    characters.forEach(
        character -> charactersByName.putIfAbsent(character.getEntityName(), character));
    return new HtmlEntityNames(
        Map.copyOf(charactersByName),
        charactersByName.keySet().stream().mapToInt(String::length).max().orElse(0));
  }

  Optional<HtmlCharacter> find(final String name) {
    return Optional.ofNullable(charactersByName.get(name));
  }
}
