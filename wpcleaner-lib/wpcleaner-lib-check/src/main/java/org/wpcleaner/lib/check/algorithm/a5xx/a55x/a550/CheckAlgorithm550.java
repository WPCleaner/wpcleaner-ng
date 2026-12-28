package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a550;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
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
import org.wpcleaner.lib.check.algorithm.tag.TimelineFunctions;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm550 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 550;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<IgnoredLinks> cachedIgnoredLinks =
      new WikiCacheKey<>(this::createIgnoredLinks);

  public CheckAlgorithm550(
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
    return analysis.getInternalLinks().stream()
        .filter(CheckAlgorithm550::isWithoutText)
        .filter(link -> !isIgnored(analysis, link))
        .map(link -> createError(analysis, link))
        .toList();
  }

  private static boolean isWithoutText(final InternalLinkElement link) {
    final String text = link.text();
    return text != null
        && (!link.target().isEmpty() || link.anchor() != null)
        && BlankText.isBlank(text);
  }

  private boolean isIgnored(final PageAnalysis analysis, final InternalLinkElement link) {
    return wikiCacheRepository.getCached(analysis.getWiki(), cachedIgnoredLinks).contains(link)
        || isInTimelineFunction(analysis, link);
  }

  private static boolean isInTimelineFunction(
      final PageAnalysis analysis, final InternalLinkElement link) {
    return analysis.getFunctions().stream()
        .filter(TimelineFunctions::isTimelineFunction)
        .anyMatch(function -> function.begin() < link.begin() && link.end() < function.end());
  }

  private static CheckError createError(
      final PageAnalysis analysis, final InternalLinkElement link) {
    final LinkArea area = LinkArea.of(analysis.getText(), link);
    return new CheckError(
        ALGORITHM_NUMBER, area.begin(), area.end(), BlankLinkReplacements.of(analysis, link, area));
  }

  private IgnoredLinks createIgnoredLinks(final WikiDefinition wiki) {
    return IgnoredLinks.of(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER),
        namespaceRepository.getTitleNormalizer(wiki));
  }
}
