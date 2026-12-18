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
import org.wpcleaner.api.repository.configuration.ConfigurationCache;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm524 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 524;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final ConfigurationCache<DuplicateConfiguration> duplicateConfigurations =
      new ConfigurationCache<>();

  public CheckAlgorithm524(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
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
    final DuplicateRules rules = getDuplicateConfiguration(analysis).rules(analysis);
    return analysis.getTemplates().stream()
        .flatMap(template -> analyzeTemplate(analysis.getText(), template, rules))
        .toList();
  }

  private DuplicateConfiguration getDuplicateConfiguration(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER);
    final WPCleanerConfiguration wpcleanerConfiguration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    return duplicateConfigurations.get(
        List.of(configuration, wpcleanerConfiguration),
        () -> DuplicateConfiguration.of(configuration, wpcleanerConfiguration));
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
