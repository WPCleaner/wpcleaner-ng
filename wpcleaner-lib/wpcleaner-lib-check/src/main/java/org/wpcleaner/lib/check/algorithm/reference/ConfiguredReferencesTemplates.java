package org.wpcleaner.lib.check.algorithm.reference;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.algorithm.ReferencesTemplates;

@Component
public class ConfiguredReferencesTemplates {

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<ReferencesTemplateDefinitions> cachedDefinitions =
      new WikiCacheKey<>(this::createDefinitions);
  private final WikiCacheKey<ReferencesTemplates> cachedReferencesListTemplates =
      new WikiCacheKey<>(this::createReferencesListTemplates);

  public ConfiguredReferencesTemplates(
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final NamespaceRepository namespaceRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
    this.namespaceRepository = namespaceRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public ReferencesTemplateDefinitions of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedDefinitions);
  }

  public ReferencesTemplates referencesListTemplates(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedReferencesListTemplates);
  }

  private ReferencesTemplateDefinitions createDefinitions(final WikiDefinition wiki) {
    return ReferencesTemplateDefinitions.of(
        wpcleanerRepository
            .getConfiguration(wiki)
            .getLines(WPCleanerParameter.REFERENCES_TEMPLATES),
        namespaceRepository.getTitleNormalizer(wiki));
  }

  private ReferencesTemplates createReferencesListTemplates(final WikiDefinition wiki) {
    return ReferencesTemplates.of(
        wpcleanerRepository
            .getConfiguration(wiki)
            .getLines(WPCleanerParameter.REFERENCES_TEMPLATES)
            .stream()
            .map(line -> ConfigurationParser.splitLine(line).getFirst())
            .toList(),
        namespaceRepository.getTitleNormalizer(wiki));
  }
}
