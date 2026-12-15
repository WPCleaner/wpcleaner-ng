package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.ConfigurationCache;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm513 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 513;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final ConfigurationCache<ErrorConfiguration> errorConfigurations =
      new ConfigurationCache<>();

  public CheckAlgorithm513(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final PageConfiguration pageConfiguration =
        PageConfiguration.of(
            errorConfigurations.get(
                List.of(configuration), () -> ErrorConfiguration.of(configuration)),
            analysis);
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
