package org.wpcleaner.api.analysis.preprocessor;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.wpcleaner.api.repository.magicword.MagicWord;

public record MagicWordIndex(
    Map<String, MagicWord> magicWordsByName,
    Map<String, List<MagicWord>> variablesByLowerCaseAlias,
    Map<String, List<MagicWord>> functionHooksByLowerCaseAlias,
    List<ModifierAlias> substModifiers,
    List<ModifierAlias> messageModifiers,
    List<ModifierAlias> rawModifiers) {

  private static final Set<String> SUBST_MODIFIERS = Set.of("subst", "safesubst");
  private static final Set<String> MESSAGE_MODIFIERS = Set.of("msgnw", "msg");
  private static final Set<String> RAW_MODIFIERS = Set.of("raw");
  private static final String FUNCTION_SUFFIX = ":";

  public MagicWordIndex {
    magicWordsByName = Map.copyOf(magicWordsByName);
    variablesByLowerCaseAlias = Map.copyOf(variablesByLowerCaseAlias);
    functionHooksByLowerCaseAlias = Map.copyOf(functionHooksByLowerCaseAlias);
    substModifiers = List.copyOf(substModifiers);
    messageModifiers = List.copyOf(messageModifiers);
    rawModifiers = List.copyOf(rawModifiers);
  }

  public static MagicWordIndex of(final List<MagicWord> magicWords) {
    return new MagicWordIndex(
        magicWords.stream()
            .collect(
                Collectors.toUnmodifiableMap(
                    MagicWord::name, Function.identity(), (first, _) -> first)),
        mapByLowerCaseAlias(magicWords, MagicWord::variable),
        mapByLowerCaseAlias(magicWords, MagicWord::functionHook),
        findModifierAliases(magicWords, SUBST_MODIFIERS),
        findModifierAliases(magicWords, MESSAGE_MODIFIERS),
        findModifierAliases(magicWords, RAW_MODIFIERS));
  }

  public Optional<MagicWord> findByName(final String name) {
    return Optional.ofNullable(magicWordsByName.get(name));
  }

  Optional<MagicWord> findVariable(final String name) {
    return findMagicWord(variablesByLowerCaseAlias, name);
  }

  Optional<MagicWord> findFunctionHook(final String name) {
    return findMagicWord(functionHooksByLowerCaseAlias, name);
  }

  private static Optional<MagicWord> findMagicWord(
      final Map<String, List<MagicWord>> magicWordsByLowerCaseAlias, final String name) {
    return magicWordsByLowerCaseAlias
        .getOrDefault(name.toLowerCase(Locale.ROOT), List.of())
        .stream()
        .filter(magicWord -> magicWord.isPossibleAlias(name))
        .findFirst();
  }

  private static Map<String, List<MagicWord>> mapByLowerCaseAlias(
      final List<MagicWord> magicWords, final Predicate<MagicWord> filter) {
    return magicWords.stream()
        .filter(filter)
        .flatMap(
            magicWord ->
                magicWord.aliases().stream()
                    .map(MagicWordIndex::removeFunctionSuffix)
                    .map(alias -> alias.toLowerCase(Locale.ROOT))
                    .distinct()
                    .map(alias -> Map.entry(alias, magicWord)))
        .collect(
            Collectors.groupingBy(
                Map.Entry::getKey,
                Collectors.mapping(Map.Entry::getValue, Collectors.toUnmodifiableList())));
  }

  private static String removeFunctionSuffix(final String alias) {
    return alias.endsWith(FUNCTION_SUFFIX) ? alias.substring(0, alias.length() - 1) : alias;
  }

  private static List<ModifierAlias> findModifierAliases(
      final List<MagicWord> magicWords, final Set<String> modifierNames) {
    return magicWords.stream()
        .filter(magicWord -> modifierNames.contains(magicWord.name()))
        .flatMap(
            magicWord ->
                magicWord.aliases().stream()
                    .map(
                        alias ->
                            new ModifierAlias(magicWord.name(), alias, magicWord.caseSensitive())))
        .toList();
  }

  public record ModifierAlias(String name, String alias, boolean caseSensitive) {}
}
