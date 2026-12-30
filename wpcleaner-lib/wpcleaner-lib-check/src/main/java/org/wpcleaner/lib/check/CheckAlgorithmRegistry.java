package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Service
public class CheckAlgorithmRegistry {

  private final List<CheckAlgorithm> algorithms;
  private final CheckWikiConfigurationRepository configurationRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<Map<PageTitle, Set<CheckAlgorithm>>> cachedWhitelistedAlgorithms =
      new WikiCacheKey<>(this::mapWhitelistedAlgorithmsByTitle);

  public CheckAlgorithmRegistry(
      final List<CheckAlgorithm> algorithms,
      final CheckWikiConfigurationRepository configurationRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.algorithms =
        algorithms.stream().sorted(Comparator.comparingInt(CheckAlgorithm::number)).toList();
    this.configurationRepository = configurationRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  public List<CheckAlgorithm> getAlgorithms() {
    return algorithms;
  }

  public List<CheckAlgorithm> getActiveAlgorithms(final WikiDefinition wiki) {
    return getAlgorithms(wiki, CheckAlgorithmConfiguration::isActive);
  }

  public List<CheckAlgorithm> getActiveAlgorithms(final PageAnalysis analysis) {
    return getAlgorithms(
        analysis.getWiki(),
        configuration ->
            configuration.isActive() && !configuration.isWhitelisted(analysis.getPageTitle()));
  }

  private List<CheckAlgorithm> getAlgorithms(
      final WikiDefinition wiki, final Predicate<CheckAlgorithmConfiguration> filter) {
    final CheckWikiConfiguration configuration = configurationRepository.getConfiguration(wiki);
    return algorithms.stream()
        .filter(
            algorithm -> configuration.getAlgorithm(algorithm.number()).filter(filter).isPresent())
        .toList();
  }

  public Set<CheckAlgorithm> getWhitelistedAlgorithms(final PageAnalysis analysis) {
    return wikiCacheRepository
        .getCached(analysis.getWiki(), cachedWhitelistedAlgorithms)
        .getOrDefault(analysis.getPageTitle(), Set.of());
  }

  private Map<PageTitle, Set<CheckAlgorithm>> mapWhitelistedAlgorithmsByTitle(
      final WikiDefinition wiki) {
    final Map<PageTitle, Set<CheckAlgorithm>> algorithmsByTitle = new HashMap<>();
    for (final CheckAlgorithm algorithm : algorithms) {
      getConfiguration(wiki, algorithm).map(CheckAlgorithmConfiguration::whitelist).stream()
          .flatMap(Set::stream)
          .forEach(
              title ->
                  algorithmsByTitle.computeIfAbsent(title, _ -> new HashSet<>()).add(algorithm));
    }
    return Map.copyOf(algorithmsByTitle);
  }

  public String getName(final WikiDefinition wiki, final CheckAlgorithm algorithm) {
    return getConfiguration(wiki, algorithm)
        .flatMap(CheckAlgorithmConfiguration::shortDescription)
        .map(HtmlEntityDecoder::decode)
        .orElseGet(algorithm::name);
  }

  public Optional<String> getDescription(
      final WikiDefinition wiki, final CheckAlgorithm algorithm) {
    return getConfiguration(wiki, algorithm).flatMap(CheckAlgorithmConfiguration::longDescription);
  }

  public Optional<String> getLink(final WikiDefinition wiki, final CheckAlgorithm algorithm) {
    return getConfiguration(wiki, algorithm).flatMap(CheckAlgorithmConfiguration::link);
  }

  public boolean isBotOnly(final WikiDefinition wiki, final CheckAlgorithm algorithm) {
    return getConfiguration(wiki, algorithm)
        .filter(CheckAlgorithmConfiguration::isBotOnly)
        .isPresent();
  }

  private Optional<CheckAlgorithmConfiguration> getConfiguration(
      final WikiDefinition wiki, final CheckAlgorithm algorithm) {
    return configurationRepository.getConfiguration(wiki).getAlgorithm(algorithm.number());
  }

  public Optional<CheckAlgorithm> findAlgorithm(final int number) {
    return algorithms.stream().filter(algorithm -> algorithm.number() == number).findFirst();
  }
}
