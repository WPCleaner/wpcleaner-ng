package org.wpcleaner.api.repository.magicword;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.preprocessor.MagicWordIndex;
import org.wpcleaner.api.analysis.wiki.RedirectMagicWordPattern;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public final class MagicWordRepository implements LogoutHook {

  private final WikiCacheRepository wikiCacheRepository;
  private final Map<WikiDefinition, List<MagicWord>> magicWords = new ConcurrentHashMap<>();
  private final WikiCacheKey<MagicWordIndex> magicWordIndexes =
      new WikiCacheKey<>(wiki -> MagicWordIndex.of(getMagicWords(wiki)));
  private final WikiCacheKey<Optional<Pattern>> redirectPatterns =
      new WikiCacheKey<>(wiki -> RedirectMagicWordPattern.of(getMagicWordIndex(wiki)));

  public MagicWordRepository(final WikiCacheRepository wikiCacheRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
  }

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
    wikiCacheRepository.clear(wiki);
  }

  public List<MagicWord> getMagicWords(final WikiDefinition wiki) {
    return magicWords.getOrDefault(wiki, List.of());
  }

  public MagicWordIndex getMagicWordIndex(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, magicWordIndexes);
  }

  public Optional<Pattern> getRedirectPattern(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, redirectPatterns);
  }

  @Override
  public void logout(final ConnectedUser user) {
    magicWords.clear();
  }
}
