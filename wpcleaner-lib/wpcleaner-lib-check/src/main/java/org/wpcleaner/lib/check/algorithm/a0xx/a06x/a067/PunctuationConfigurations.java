package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a067;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.algorithm.ReferenceGrouper;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
class PunctuationConfigurations {

  private static final String PARAMETER_ABBREVIATIONS = "abbreviations";
  private static final String PARAMETER_SAFE_TEMPLATES = "safe_templates";
  private static final String PARAMETER_SEPARATOR = "separator";
  private static final String GROUPING_PUNCTUATION = ",;.'";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<PunctuationConfiguration> cachedConfiguration =
      new WikiCacheKey<>(this::createConfiguration);

  PunctuationConfigurations(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  PunctuationConfiguration of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedConfiguration);
  }

  private PunctuationConfiguration createConfiguration(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, CheckAlgorithm067.ALGORITHM_NUMBER);
    final String separator = configuration.getString(PARAMETER_SEPARATOR).orElse("");
    final PageTitleNormalizer titleNormalizer = namespaceRepository.getTitleNormalizer(wiki);
    final Map<PageTitle, Set<String>> safeTemplates = new HashMap<>();
    configuration
        .getTemplateParameters(PARAMETER_SAFE_TEMPLATES, PARAMETER_SAFE_TEMPLATES)
        .parameters()
        .forEach(
            (name, parameters) ->
                titleNormalizer
                    .normalizeTemplateTitle(name)
                    .ifPresent(title -> safeTemplates.put(title, parameters)));
    return new PunctuationConfiguration(
        separator,
        configuration.getStrings(PARAMETER_ABBREVIATIONS).stream()
            .map(String::trim)
            .filter(abbreviation -> !abbreviation.isEmpty())
            .toList(),
        safeTemplates,
        new ReferenceGrouper(GROUPING_PUNCTUATION, separator, true, Set.of()));
  }
}
