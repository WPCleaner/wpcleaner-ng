package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a048;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Set;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateGroups;

@Component
class IgnoredTemplates {

  private static final String PARAMETER_IGNORE_GROUPS = "ignore_groups";
  private static final String PARAMETER_IGNORE_TEMPLATES = "ignore_templates";
  private static final String PARAMETER_TEMPLATE_GROUPS = "template_groups";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<Set<PageTitle>> cachedIgnoredTemplates =
      new WikiCacheKey<>(this::findIgnoredTemplates);

  IgnoredTemplates(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  Set<PageTitle> of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedIgnoredTemplates);
  }

  private Set<PageTitle> findIgnoredTemplates(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, CheckAlgorithm048.ALGORITHM_NUMBER);
    final TemplateGroups groups =
        configuration.getTemplateGroups(
            PARAMETER_TEMPLATE_GROUPS, wpcleanerRepository.getConfiguration(wiki));
    return namespaceRepository
        .getTitleNormalizer(wiki)
        .normalizeTemplateTitles(
            configuration.getTemplateNames(
                PARAMETER_IGNORE_TEMPLATES, PARAMETER_IGNORE_GROUPS, groups));
  }
}
