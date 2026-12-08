package org.wpcleaner.lib.check.algorithm.sortkey;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;

public record SortKeyReplacements(
    Map<Character, CharacterReplacement> configuredReplacements, WikiDefinition wiki) {

  private static final int SPECIAL_CHARACTERS_ALGORITHM_NUMBER = 6;
  private static final String PARAMETER_REPLACEMENTS = "replacements";
  private static final String FIELD_CHARACTER = "character";
  private static final String FIELD_REPLACEMENT = "replacement";
  private static final String FIELD_WORD = "word";
  private static final List<String> REPLACEMENTS_FIELDS =
      List.of(FIELD_CHARACTER, FIELD_REPLACEMENT, FIELD_WORD);

  public SortKeyReplacements {
    configuredReplacements = Map.copyOf(configuredReplacements);
  }

  public static SortKeyReplacements of(
      final CheckWikiConfiguration configuration, final WikiDefinition wiki) {
    final Map<Character, CharacterReplacement> configuredReplacements = new HashMap<>();
    configuration
        .getAlgorithm(SPECIAL_CHARACTERS_ALGORITHM_NUMBER)
        .map(algorithm -> algorithm.getFieldValues(PARAMETER_REPLACEMENTS, REPLACEMENTS_FIELDS))
        .orElse(List.of())
        .stream()
        .filter(fieldValues -> isValid(fieldValues, wiki))
        .forEach(
            fieldValues ->
                configuredReplacements.put(
                    fieldValues.getOrDefault(FIELD_CHARACTER, "").charAt(0),
                    new CharacterReplacement(
                        fieldValues.getOrDefault(FIELD_REPLACEMENT, ""),
                        Boolean.parseBoolean(fieldValues.getOrDefault(FIELD_WORD, "")))));
    return new SortKeyReplacements(configuredReplacements, wiki);
  }

  public boolean isAuthorized(final char character) {
    return SpecialCharacters.isAuthorized(character, wiki);
  }

  public Optional<CharacterReplacement> findReplacement(final char character) {
    return Optional.ofNullable(configuredReplacements.get(character))
        .or(
            () ->
                SpecialCharacters.findReplacement(character, wiki)
                    .map(text -> new CharacterReplacement(text, false)));
  }

  public String replaceSpecialCharacters(final String text) {
    final SortKeyBuilder sortKey = new SortKeyBuilder();
    text.chars()
        .mapToObj(character -> (char) character)
        .forEach(
            character ->
                findReplacement(character)
                    .filter(_ -> !isAuthorized(character))
                    .ifPresentOrElse(
                        sortKey::append, () -> sortKey.append(String.valueOf(character))));
    return sortKey.toString();
  }

  private static boolean isValid(final Map<String, String> fieldValues, final WikiDefinition wiki) {
    final String character = fieldValues.getOrDefault(FIELD_CHARACTER, "");
    final String replacement = fieldValues.getOrDefault(FIELD_REPLACEMENT, "").trim();
    return character.length() == 1
        && !replacement.isEmpty()
        && replacement
            .chars()
            .allMatch(
                replacementCharacter ->
                    SpecialCharacters.isAuthorized((char) replacementCharacter, wiki));
  }
}
