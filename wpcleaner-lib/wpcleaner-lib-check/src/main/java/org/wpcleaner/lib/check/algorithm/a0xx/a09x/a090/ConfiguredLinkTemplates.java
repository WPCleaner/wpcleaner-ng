package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a090;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
class ConfiguredLinkTemplates {

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<LinkTemplates> cachedLinkTemplates =
      new WikiCacheKey<>(this::createLinkTemplates);

  ConfiguredLinkTemplates(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  LinkTemplates of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedLinkTemplates);
  }

  private LinkTemplates createLinkTemplates(final WikiDefinition wiki) {
    return LinkTemplates.of(
        checkWikiRepository.getAlgorithmConfiguration(wiki, CheckAlgorithm090.ALGORITHM_NUMBER));
  }
}
