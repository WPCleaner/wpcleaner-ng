package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a106;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnScanner;

@Component
public class CheckAlgorithm106 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 106;

  private final IssnScanner issnScanner;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final SuggestedIdentifierTemplates suggestedTemplates;

  public CheckAlgorithm106(
      final IssnScanner issnScanner,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final SuggestedIdentifierTemplates suggestedTemplates) {
    this.issnScanner = issnScanner;
    this.wpcleanerRepository = wpcleanerRepository;
    this.suggestedTemplates = suggestedTemplates;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final WPCleanerConfiguration configuration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final IncorrectIssnFinder finder =
        new IncorrectIssnFinder(
            analysis,
            configuration,
            new IssnCorrections(
                analysis,
                suggestedTemplates.of(analysis.getWiki(), WPCleanerParameter.ISSN_TEMPLATES)));
    return issnScanner.scan(analysis).stream()
        .map(issn -> finder.find(issn, ALGORITHM_NUMBER))
        .flatMap(Optional::stream)
        .toList();
  }
}
