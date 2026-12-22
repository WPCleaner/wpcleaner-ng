package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm513 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 513;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<PageConfiguration> cachedPageConfigurations =
      new WikiCacheKey<>(this::createPageConfiguration);

  public CheckAlgorithm513(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  private PageConfiguration createPageConfiguration(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER);
    return PageConfiguration.of(
        ErrorConfiguration.of(configuration), namespaceRepository.getTitleNormalizer(wiki));
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final PageConfiguration pageConfiguration =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedPageConfigurations);
    final ExternalLinkAnalyzer linkAnalyzer = new ExternalLinkAnalyzer(analysis, pageConfiguration);
    final TemplateParameterAnalyzer parameterAnalyzer =
        new TemplateParameterAnalyzer(analysis, pageConfiguration);
    return Stream.concat(
            analysis.getExternalLinks().stream()
                .flatMap(link -> linkAnalyzer.analyze(link).stream()),
            analysis.getTemplates().stream()
                .flatMap(template -> parameterAnalyzer.analyze(template).stream()))
        .toList();
  }
}
