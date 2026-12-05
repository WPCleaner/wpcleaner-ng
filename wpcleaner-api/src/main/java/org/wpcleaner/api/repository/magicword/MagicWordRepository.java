package org.wpcleaner.api.repository.magicword;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class MagicWordRepository implements LogoutHook {

  private final Map<WikiDefinition, List<MagicWord>> magicWords = new ConcurrentHashMap<>();

  public void addMagicWord(final WikiDefinition wiki, final MagicWord magicWord) {
    magicWords.merge(
        wiki,
        List.of(magicWord),
        (wikiMagicWords, _) ->
            wikiMagicWords.stream()
                    .map(MagicWord::name)
                    .anyMatch(value -> Objects.equals(value, magicWord.name()))
                ? wikiMagicWords
                : Stream.concat(wikiMagicWords.stream(), Stream.of(magicWord))
                    .sorted(Comparator.comparing(MagicWord::name))
                    .toList());
  }

  public List<MagicWord> getMagicWords(final WikiDefinition wiki) {
    return magicWords.getOrDefault(wiki, List.of());
  }

  @Override
  public void logout(final ConnectedUser user) {
    magicWords.clear();
  }
}
