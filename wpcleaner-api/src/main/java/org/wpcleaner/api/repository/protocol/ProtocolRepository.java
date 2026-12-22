package org.wpcleaner.api.repository.protocol;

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
import org.wpcleaner.api.analysis.magiclink.MagicLinkPattern;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public final class ProtocolRepository implements LogoutHook {

  private final WikiCacheRepository wikiCacheRepository;
  private final Map<WikiDefinition, List<Protocol>> protocols = new ConcurrentHashMap<>();
  private final WikiCacheKey<MagicLinkPattern> magicLinkPatterns =
      new WikiCacheKey<>(wiki -> MagicLinkPattern.of(getProtocols(wiki)));

  public ProtocolRepository(final WikiCacheRepository wikiCacheRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public void addProtocol(final WikiDefinition wiki, final Protocol protocol) {
    protocols.merge(
        wiki,
        List.of(protocol),
        (wikiProtocols, _) ->
            wikiProtocols.stream()
                    .map(Protocol::value)
                    .anyMatch(value -> Objects.equals(value, protocol.value()))
                ? wikiProtocols
                : Stream.concat(wikiProtocols.stream(), Stream.of(protocol))
                    .sorted(Comparator.comparing(Protocol::value))
                    .toList());
    wikiCacheRepository.clear(wiki);
  }

  public List<Protocol> getProtocols(final WikiDefinition wiki) {
    return protocols.getOrDefault(wiki, List.of());
  }

  public MagicLinkPattern getMagicLinkPattern(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, magicLinkPatterns);
  }

  @Override
  public void logout(final ConnectedUser user) {
    protocols.clear();
  }
}
