package org.wpcleaner.api.repository.namespace;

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
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public final class NamespaceRepository implements LogoutHook {

  private final WikiCacheRepository wikiCacheRepository;
  private final Map<WikiDefinition, List<Namespace>> namespaces = new ConcurrentHashMap<>();
  private final WikiCacheKey<PageTitleNormalizer> titleNormalizers =
      new WikiCacheKey<>(wiki -> new PageTitleNormalizer(getNamespaces(wiki)));

  public NamespaceRepository(final WikiCacheRepository wikiCacheRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public void addNamespace(final WikiDefinition wiki, final Namespace namespace) {
    namespaces.merge(
        wiki,
        List.of(namespace),
        (wikiNamespaces, _) ->
            wikiNamespaces.stream()
                    .map(Namespace::id)
                    .anyMatch(id -> Objects.equals(id, namespace.id()))
                ? wikiNamespaces
                : Stream.concat(wikiNamespaces.stream(), Stream.of(namespace))
                    .sorted(Comparator.comparingInt(Namespace::id))
                    .toList());
    wikiCacheRepository.clear(wiki);
  }

  public List<Namespace> getNamespaces(final WikiDefinition wiki) {
    return namespaces.getOrDefault(wiki, List.of());
  }

  public PageTitleNormalizer getTitleNormalizer(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, titleNormalizers);
  }

  @Override
  public void logout(final ConnectedUser user) {
    namespaces.clear();
  }
}
