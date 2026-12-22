package org.wpcleaner.api.repository.configuration;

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
public class WPCleanerConfigurationRepository implements LogoutHook {

  private final WikiCacheRepository wikiCacheRepository;
  private final Map<WikiDefinition, WPCleanerConfiguration> configurations =
      new ConcurrentHashMap<>();

  public WPCleanerConfigurationRepository(final WikiCacheRepository wikiCacheRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public void setConfiguration(
      final WikiDefinition wiki, final WPCleanerConfiguration configuration) {
    configurations.put(wiki, configuration);
    wikiCacheRepository.clear(wiki);
  }

  public WPCleanerConfiguration getConfiguration(final WikiDefinition wiki) {
    return configurations.getOrDefault(wiki, WPCleanerConfiguration.EMPTY);
  }

  @Override
  public void logout(final ConnectedUser user) {
    configurations.clear();
  }
}
