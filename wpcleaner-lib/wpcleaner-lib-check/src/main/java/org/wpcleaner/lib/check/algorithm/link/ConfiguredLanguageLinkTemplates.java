package org.wpcleaner.lib.check.algorithm.link;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class ConfiguredLanguageLinkTemplates {

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<List<LanguageLinkTemplate>> cachedTemplates =
      new WikiCacheKey<>(this::createTemplates);

  public ConfiguredLanguageLinkTemplates(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public List<LanguageLinkTemplate> of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedTemplates);
  }

  private List<LanguageLinkTemplate> createTemplates(final WikiDefinition wiki) {
    return LanguageLinkTemplate.of(checkWikiRepository.getConfiguration(wiki));
  }
}
