package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a548;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.link.IgnoredLinks;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm548 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 548;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<IgnoredLinks> cachedIgnoredLinks =
      new WikiCacheKey<>(this::createIgnoredLinks);

  public CheckAlgorithm548(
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
    if (!analysis.getPageTitle().isInMainNamespace()) {
      return List.of();
    }
    return Stream.of(
            analysis.getInternalLinks().stream()
                .flatMap(link -> createInternalLinkError(analysis, link).stream()),
            analysis.getExternalLinks().stream()
                .flatMap(link -> LabelledLink.of(link).stream())
                .flatMap(link -> createError(analysis, link).stream()),
            analysis.getInterwikiLinks().stream()
                .flatMap(link -> LabelledLink.of(link).stream())
                .flatMap(link -> createError(analysis, link).stream()))
        .flatMap(errors -> errors)
        .toList();
  }

  private Optional<CheckError> createInternalLinkError(
      final PageAnalysis analysis, final InternalLinkElement link) {
    return LabelledLink.of(link)
        .flatMap(labelledLink -> createError(analysis, labelledLink))
        .filter(
            error ->
                !wikiCacheRepository
                    .getCached(analysis.getWiki(), cachedIgnoredLinks)
                    .contains(link));
  }

  private static Optional<CheckError> createError(
      final PageAnalysis analysis, final LabelledLink link) {
    return TrailingPunctuation.find(link.label())
        .map(
            punctuation ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    link.begin(),
                    link.end(),
                    List.of(link.replacement(analysis, punctuation))));
  }

  private IgnoredLinks createIgnoredLinks(final WikiDefinition wiki) {
    return IgnoredLinks.of(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER),
        namespaceRepository.getTitleNormalizer(wiki));
  }
}
