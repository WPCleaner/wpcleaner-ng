package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a521;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm521 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 521;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<DateConfiguration> cachedDateConfigurations =
      new WikiCacheKey<>(this::createDateConfiguration);

  public CheckAlgorithm521(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getTemplates().isEmpty()) {
      return List.of();
    }
    final DateConfiguration configuration =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedDateConfigurations);
    final Map<PageTitle, Map<String, List<DateFormat>>> formatsByTemplate =
        configuration.formatsByTemplate();
    if (formatsByTemplate.isEmpty()) {
      return List.of();
    }
    final PageDates page = new PageDates(analysis, configuration.months());
    return analysis.getTemplates().stream()
        .flatMap(
            template ->
                Optional.ofNullable(formatsByTemplate.get(template.title()))
                    .map(formatsByParameter -> analyzeTemplate(page, template, formatsByParameter))
                    .orElseGet(Stream::empty))
        .toList();
  }

  private DateConfiguration createDateConfiguration(final WikiDefinition wiki) {
    return DateConfiguration.of(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER),
        wpcleanerRepository.getConfiguration(wiki),
        namespaceRepository.getTitleNormalizer(wiki));
  }

  private static Stream<CheckError> analyzeTemplate(
      final PageDates page,
      final TemplateElement template,
      final Map<String, List<DateFormat>> formatsByParameter) {
    return IdentifierTemplateParameter.of(template).stream()
        .flatMap(
            parameter ->
                Optional.ofNullable(formatsByParameter.get(parameter.name()))
                    .flatMap(formats -> analyzeParameter(page, parameter, formats))
                    .stream());
  }

  private static Optional<CheckError> analyzeParameter(
      final PageDates page,
      final IdentifierTemplateParameter parameter,
      final List<DateFormat> formats) {
    final int begin = parameter.valueBegin(page.text());
    final int end = begin + parameter.parameter().value().strip().length();
    if (!page.hasDate(begin, end)
        || formats.stream().anyMatch(format -> format.matches(page, begin, end))) {
      return Optional.empty();
    }
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            begin,
            end,
            formats.stream().map(format -> new Information(format.format())).toList()));
  }
}
