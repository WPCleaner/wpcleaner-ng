package org.wpcleaner.api.repository.interwiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public final class InterwikiRepository implements LogoutHook {

  private final WikiCacheRepository wikiCacheRepository;
  private final Map<WikiDefinition, List<Interwiki>> interwikis = new ConcurrentHashMap<>();
  private final WikiCacheKey<Map<String, Interwiki>> interwikisByLowerCasePrefix =
      new WikiCacheKey<>(wiki -> mapInterwikisByLowerCasePrefix(getInterwikis(wiki)));

  public InterwikiRepository(final WikiCacheRepository wikiCacheRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public void addInterwiki(final WikiDefinition wiki, final Interwiki interwiki) {
    interwikis.merge(
        wiki,
        List.of(interwiki),
        (wikiInterwikis, _) ->
            wikiInterwikis.stream()
                    .map(Interwiki::prefix)
                    .anyMatch(prefix -> Objects.equals(prefix, interwiki.prefix()))
                ? wikiInterwikis
                : Stream.concat(wikiInterwikis.stream(), Stream.of(interwiki))
                    .sorted(Comparator.comparing(Interwiki::prefix))
                    .toList());
    wikiCacheRepository.clear(wiki);
  }

  public List<Interwiki> getInterwikis(final WikiDefinition wiki) {
    return interwikis.getOrDefault(wiki, List.of());
  }

  public Map<String, Interwiki> getInterwikisByLowerCasePrefix(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, interwikisByLowerCasePrefix);
  }

  private static Map<String, Interwiki> mapInterwikisByLowerCasePrefix(
      final List<Interwiki> interwikis) {
    final Map<String, Interwiki> interwikisByPrefix = new HashMap<>();
    interwikis.forEach(
        interwiki ->
            interwikisByPrefix.putIfAbsent(interwiki.prefix().toLowerCase(Locale.ROOT), interwiki));
    return Map.copyOf(interwikisByPrefix);
  }

  @Override
  public void logout(final ConnectedUser user) {
    interwikis.clear();
  }
}
