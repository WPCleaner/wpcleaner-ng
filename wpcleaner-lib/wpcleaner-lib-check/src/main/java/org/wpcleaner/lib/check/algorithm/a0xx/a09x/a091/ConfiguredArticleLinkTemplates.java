package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a091;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.algorithm.link.ArticleLink;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

@Component
class ConfiguredArticleLinkTemplates {

  private static final String PARAMETER_LINK_TEMPLATES = "link_templates";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<List<TemplateDefinition>> cachedLinkTemplates =
      new WikiCacheKey<>(this::createLinkTemplates);

  ConfiguredArticleLinkTemplates(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  List<TemplateDefinition> of(final WikiDefinition wiki) {
    return wikiCacheRepository.getCached(wiki, cachedLinkTemplates);
  }

  private List<TemplateDefinition> createLinkTemplates(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, CheckAlgorithm091.ALGORITHM_NUMBER);
    return configuration.getTemplateDefinitions(
        PARAMETER_LINK_TEMPLATES, List.of(ArticleLink.URL_FIELD, ArticleLink.TEXT_FIELD));
  }
}
