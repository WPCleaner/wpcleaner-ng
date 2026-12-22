package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Component
public class IdentifierHelpRequests {

  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<IdentifierHelpRequest> isbnHelpRequests;
  private final WikiCacheKey<IdentifierHelpRequest> issnHelpRequests;

  public IdentifierHelpRequests(
      final WikiCacheRepository wikiCacheRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
    this.isbnHelpRequests =
        new WikiCacheKey<>(
            wiki ->
                new IdentifierHelpRequest(
                    wpcleanerRepository.getConfiguration(wiki),
                    WPCleanerParameter.ISBN_HELP_NEEDED_TEMPLATES,
                    WPCleanerParameter.ISBN_HELP_NEEDED_COMMENT));
    this.issnHelpRequests =
        new WikiCacheKey<>(
            wiki ->
                new IdentifierHelpRequest(
                    wpcleanerRepository.getConfiguration(wiki),
                    WPCleanerParameter.ISSN_HELP_NEEDED_TEMPLATES,
                    WPCleanerParameter.ISSN_HELP_NEEDED_COMMENT));
  }

  public IdentifierHelpRequest isbn(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, isbnHelpRequests);
  }

  public IdentifierHelpRequest issn(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, issnHelpRequests);
  }
}
