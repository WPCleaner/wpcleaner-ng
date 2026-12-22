package org.wpcleaner.lib.check.configuration;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class CheckWikiConfigurationRepository implements LogoutHook {

  private final WikiCacheRepository wikiCacheRepository;
  private final Map<WikiDefinition, CheckWikiConfiguration> configurations =
      new ConcurrentHashMap<>();

  public CheckWikiConfigurationRepository(final WikiCacheRepository wikiCacheRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public void setConfiguration(
      final WikiDefinition wiki, final CheckWikiConfiguration configuration) {
    configurations.put(wiki, configuration);
    wikiCacheRepository.clear(wiki);
  }

  public CheckWikiConfiguration getConfiguration(final WikiDefinition wiki) {
    return configurations.getOrDefault(wiki, CheckWikiConfiguration.EMPTY);
  }

  public CheckAlgorithmConfiguration getAlgorithmConfiguration(
      final WikiDefinition wiki, final int algorithmNumber) {
    return getConfiguration(wiki)
        .getAlgorithm(algorithmNumber)
        .orElseGet(() -> new CheckAlgorithmConfiguration(algorithmNumber, Map.of()));
  }

  public boolean isActive(final WikiDefinition wiki, final int algorithmNumber) {
    return getConfiguration(wiki)
        .getAlgorithm(algorithmNumber)
        .filter(CheckAlgorithmConfiguration::isActive)
        .isPresent();
  }

  @Override
  public void logout(final ConnectedUser user) {
    configurations.clear();
  }
}
