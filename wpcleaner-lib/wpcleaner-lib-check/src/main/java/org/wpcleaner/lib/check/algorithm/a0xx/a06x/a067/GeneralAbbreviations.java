package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a067;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Component
class GeneralAbbreviations {

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<List<GeneralAbbreviation>> cachedGeneralAbbreviations =
      new WikiCacheKey<>(this::findGeneralAbbreviations);

  GeneralAbbreviations(
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  List<GeneralAbbreviation> of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedGeneralAbbreviations);
  }

  private List<GeneralAbbreviation> findGeneralAbbreviations(final WikiDefinition wiki) {
    return GeneralAbbreviation.of(
        wpcleanerRepository.getConfiguration(wiki).getLines(WPCleanerParameter.ABBREVIATIONS));
  }
}
