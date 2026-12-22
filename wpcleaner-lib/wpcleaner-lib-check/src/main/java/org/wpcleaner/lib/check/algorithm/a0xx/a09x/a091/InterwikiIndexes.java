package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a091;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.interwiki.InterwikiRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
class InterwikiIndexes {

  private static final String PARAMETER_ONLY_LANGUAGE = "only_language";
  private static final String PARAMETER_ONLY_LOCAL = "only_local";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final InterwikiRepository interwikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<InterwikiIndex> cachedInterwikis =
      new WikiCacheKey<>(this::createInterwikiIndex);

  InterwikiIndexes(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final InterwikiRepository interwikiRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.interwikiRepository = interwikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  InterwikiIndex of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedInterwikis);
  }

  private InterwikiIndex createInterwikiIndex(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, CheckAlgorithm091.ALGORITHM_NUMBER);
    return InterwikiIndex.of(
        interwikiRepository.getInterwikis(wiki),
        wiki,
        configuration.getBoolean(PARAMETER_ONLY_LANGUAGE, true),
        configuration.getBoolean(PARAMETER_ONLY_LOCAL, true));
  }
}
