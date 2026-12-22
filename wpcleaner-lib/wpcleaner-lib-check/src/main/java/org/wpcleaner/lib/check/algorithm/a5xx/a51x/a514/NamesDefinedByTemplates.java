package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a514;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateGroups;

@Component
class NamesDefinedByTemplates {

  private static final String PARAMETER_REF_BY_TEMPLATE = "ref_by_template";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<Map<PageTitle, List<String>>> cachedNamesByTemplate =
      new WikiCacheKey<>(this::findNamesByTemplate);

  NamesDefinedByTemplates(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final NamespaceRepository namespaceRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.namespaceRepository = namespaceRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  Map<PageTitle, List<String>> of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedNamesByTemplate);
  }

  private Map<PageTitle, List<String>> findNamesByTemplate(final WikiDefinition wiki) {
    final PageTitleNormalizer titleNormalizer = namespaceRepository.getTitleNormalizer(wiki);
    final Map<PageTitle, List<String>> namesByTemplate = new HashMap<>();
    checkWikiRepository
        .getAlgorithmConfiguration(wiki, CheckAlgorithm514.ALGORITHM_NUMBER)
        .getTemplateParameterLists(
            PARAMETER_REF_BY_TEMPLATE,
            TemplateGroups.of(wpcleanerRepository.getConfiguration(wiki)))
        .forEach(
            (template, names) ->
                titleNormalizer
                    .normalizeTemplateTitle(template)
                    .ifPresent(
                        title ->
                            namesByTemplate.merge(
                                title,
                                names,
                                (first, second) ->
                                    Stream.concat(first.stream(), second.stream()).toList())));
    return Map.copyOf(namesByTemplate);
  }
}
