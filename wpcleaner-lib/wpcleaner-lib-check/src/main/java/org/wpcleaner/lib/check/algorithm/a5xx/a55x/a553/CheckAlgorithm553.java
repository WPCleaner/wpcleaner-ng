package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a553;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm553 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 553;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<SeparationRules> cachedRules = new WikiCacheKey<>(this::createRules);

  public CheckAlgorithm553(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getInternalLinks().isEmpty()) {
      return List.of();
    }
    return analysis.getClosedTags(WikiTagType.NOWIKI).stream()
        .filter(CheckAlgorithm553::isEmpty)
        .flatMap(nowiki -> findNowikiAfterLink(analysis, nowiki).stream())
        .map(found -> createError(analysis, found))
        .toList();
  }

  private static boolean isEmpty(final ClosedTagElement nowiki) {
    return !(nowiki.element() instanceof CompleteTagElement complete)
        || complete.startTag().end() == complete.endTag().begin();
  }

  private static Optional<NowikiAfterLink> findNowikiAfterLink(
      final PageAnalysis analysis, final ClosedTagElement nowiki) {
    return analysis.getInternalLinks().stream()
        .filter(link -> link.end() == nowiki.begin())
        .findFirst()
        .map(link -> NowikiAfterLink.of(analysis.getText(), link, nowiki));
  }

  private CheckError createError(final PageAnalysis analysis, final NowikiAfterLink found) {
    final SeparationRules rules = wikiCacheRepository.getCached(analysis.getWiki(), cachedRules);
    return new CheckError(
        ALGORITHM_NUMBER,
        found.link().begin(),
        found.end(),
        NowikiSuggestions.of(analysis, rules, found));
  }

  private SeparationRules createRules(final WikiDefinition wiki) {
    return SeparationRules.of(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER));
  }
}
