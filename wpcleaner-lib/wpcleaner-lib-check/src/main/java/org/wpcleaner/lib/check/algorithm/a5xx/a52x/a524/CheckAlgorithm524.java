package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a524;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm524 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 524;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<DuplicateRules> cachedRules = new WikiCacheKey<>(this::createRules);

  public CheckAlgorithm524(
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
    final DuplicateRules rules = wikiCacheRepository.getCached(analysis.getWiki(), cachedRules);
    return analysis.getTemplates().stream()
        .flatMap(template -> analyzeTemplate(analysis.getText(), template, rules))
        .toList();
  }

  private DuplicateRules createRules(final WikiDefinition wiki) {
    return DuplicateConfiguration.of(
            checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER),
            wpcleanerRepository.getConfiguration(wiki))
        .rules(namespaceRepository.getTitleNormalizer(wiki));
  }

  private static Stream<CheckError> analyzeTemplate(
      final String text, final TemplateElement template, final DuplicateRules rules) {
    final List<IdentifierTemplateParameter> parameters = IdentifierTemplateParameter.of(template);
    final Map<String, Integer> lastIndexByName = new HashMap<>();
    final List<CheckError> errors = new ArrayList<>();
    for (int index = 0; index < parameters.size(); index++) {
      final Integer previousIndex = lastIndexByName.put(parameters.get(index).name(), index);
      if (previousIndex != null) {
        errors.add(
            new DuplicateArgument(text, template, parameters, previousIndex, index)
                .createError(rules));
      }
    }
    return errors.stream();
  }
}
