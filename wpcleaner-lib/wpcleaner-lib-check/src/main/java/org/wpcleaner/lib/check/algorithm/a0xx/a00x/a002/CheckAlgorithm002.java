package org.wpcleaner.lib.check.algorithm.a0xx.a00x.a002;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.TextExclusions;
import org.wpcleaner.lib.check.algorithm.tag.AnchorTemplate;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm002 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 2;
  private static final String PARAMETER_CLEAR_ALL = "clear_all";
  private static final String PARAMETER_CLEAR_LEFT = "clear_left";
  private static final String PARAMETER_CLEAR_RIGHT = "clear_right";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<List<AnchorTemplate>> cachedAnchorTemplates =
      new WikiCacheKey<>(this::createAnchorTemplates);

  public CheckAlgorithm002(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER);
    final WPCleanerConfiguration wpcleanerConfiguration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final ClearReplacements clearReplacements =
        new ClearReplacements(
            configuration.getString(PARAMETER_CLEAR_ALL).orElse(null),
            configuration.getString(PARAMETER_CLEAR_LEFT).orElse(null),
            configuration.getString(PARAMETER_CLEAR_RIGHT).orElse(null));
    final TextExclusions exclusions = TextExclusions.of(analysis);
    final List<CheckError> incorrectVoidTags =
        new IncorrectVoidTags(analysis, exclusions, getVoidTagKind(wpcleanerConfiguration))
            .analyze(ALGORITHM_NUMBER);
    return Stream.of(
            incorrectVoidTags.stream(),
            new VoidTagAttributes(analysis, clearReplacements)
                .analyze(ALGORITHM_NUMBER).stream()
                    .filter(error -> !overlaps(error, incorrectVoidTags)),
            new SelfClosedTags(
                    analysis,
                    clearReplacements,
                    wikiCacheRepository.getCached(analysis.getWiki(), cachedAnchorTemplates))
                .analyze(ALGORITHM_NUMBER).stream(),
            new IncorrectEndTags(analysis, exclusions).analyze(ALGORITHM_NUMBER).stream())
        .flatMap(errors -> errors)
        .sorted(Comparator.comparingInt(CheckError::begin))
        .toList();
  }

  private static TagKind getVoidTagKind(final WPCleanerConfiguration configuration) {
    return configuration
            .getString(WPCleanerParameter.CLOSE_SELF_CLOSING_TAGS)
            .map(Boolean::parseBoolean)
            .orElse(true)
        ? TagKind.SELF_CLOSING
        : TagKind.START;
  }

  private static boolean overlaps(final CheckError error, final List<CheckError> errors) {
    return errors.stream()
        .anyMatch(other -> other.begin() < error.end() && error.begin() < other.end());
  }

  private List<AnchorTemplate> createAnchorTemplates(final WikiDefinition wiki) {
    return AnchorTemplate.read(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER),
        wpcleanerRepository.getConfiguration(wiki));
  }
}
