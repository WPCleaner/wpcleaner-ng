package org.wpcleaner.lib.check.algorithm.a5xx.a56x.a566;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
class AbbreviationConfigurations {

  private static final String PARAMETER_CATEGORIES = "categories";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<AbbreviationConfiguration> cachedConfiguration =
      new WikiCacheKey<>(this::createConfiguration);

  AbbreviationConfigurations(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  AbbreviationConfiguration of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedConfiguration);
  }

  private AbbreviationConfiguration createConfiguration(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, CheckAlgorithm566.ALGORITHM_NUMBER);
    return new AbbreviationConfiguration(
        ReplacementConfiguration.of(configuration),
        TemplateConfiguration.of(configuration),
        configuration.getUnsplitStrings(PARAMETER_CATEGORIES));
  }
}
