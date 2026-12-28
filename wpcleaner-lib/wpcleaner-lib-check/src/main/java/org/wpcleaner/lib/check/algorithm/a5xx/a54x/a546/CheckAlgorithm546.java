package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a546;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm546 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 546;
  private static final char NEW_LINE = '\n';

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<CategorizingTemplates> cachedTemplates =
      new WikiCacheKey<>(this::createCategorizingTemplates);

  public CheckAlgorithm546(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (!analysis.getPageTitle().isInMainNamespace()
        || !analysis.getCategories().isEmpty()
        || analysis.getRedirect().isPresent()
        || isCategorizedByTemplate(analysis)) {
      return List.of();
    }
    return List.of(createErrorOnLastLine(analysis.getText()));
  }

  private boolean isCategorizedByTemplate(final PageAnalysis analysis) {
    if (analysis.getTemplates().isEmpty()) {
      return false;
    }
    final CategorizingTemplates categorizing =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedTemplates);
    return analysis.getTemplates().stream().anyMatch(categorizing::isCategorizing);
  }

  private CategorizingTemplates createCategorizingTemplates(final WikiDefinition wiki) {
    return CategorizingTemplates.of(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER),
        namespaceRepository.getTitleNormalizer(wiki));
  }

  private static CheckError createErrorOnLastLine(final String text) {
    final int end = text.stripTrailing().length();
    final int begin = text.lastIndexOf(NEW_LINE, end - 1) + 1;
    return new CheckError(ALGORITHM_NUMBER, begin, end, List.of());
  }
}
