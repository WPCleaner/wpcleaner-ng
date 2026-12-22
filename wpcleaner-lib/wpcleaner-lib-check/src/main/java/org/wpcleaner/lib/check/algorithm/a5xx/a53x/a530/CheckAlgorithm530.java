package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a530;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.ConfiguredIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.MagicLinkIdentifier;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplates;

@Component
public class CheckAlgorithm530 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 530;

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final SuggestedIdentifierTemplates suggestedTemplates;
  private final ConfiguredIdentifierTemplates configuredTemplates;

  public CheckAlgorithm530(
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final SuggestedIdentifierTemplates suggestedTemplates,
      final ConfiguredIdentifierTemplates configuredTemplates) {
    this.wpcleanerRepository = wpcleanerRepository;
    this.suggestedTemplates = suggestedTemplates;
    this.configuredTemplates = configuredTemplates;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return MagicLinkIdentifier.RFC.suggestLinks(
        ALGORITHM_NUMBER,
        analysis,
        wpcleanerRepository.getConfiguration(analysis.getWiki()),
        suggestedTemplates,
        configuredTemplates);
  }
}
