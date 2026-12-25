package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class ConfiguredTitleTemplates {

  private static final String PARAMETER_TEMPLATES = "templates";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final Map<Integer, WikiCacheKey<Set<PageTitle>>> titleTemplatesCacheKeys =
      new ConcurrentHashMap<>();

  public ConfiguredTitleTemplates(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final NamespaceRepository namespaceRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.namespaceRepository = namespaceRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public Set<PageTitle> of(final WikiDefinition wiki, final int algorithm) {
    return wikiCacheRepository.getCached(
        wiki,
        titleTemplatesCacheKeys.computeIfAbsent(
            algorithm,
            key -> new WikiCacheKey<>(cachedWiki -> createTitleTemplates(cachedWiki, key))));
  }

  private Set<PageTitle> createTitleTemplates(final WikiDefinition wiki, final int algorithm) {
    return namespaceRepository
        .getTitleNormalizer(wiki)
        .normalizeTemplateTitles(
            checkWikiRepository
                .getAlgorithmConfiguration(wiki, algorithm)
                .getStrings(PARAMETER_TEMPLATES));
  }
}
