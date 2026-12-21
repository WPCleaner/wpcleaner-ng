package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a530;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.magiclink.MagicLinkType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierInterwiki;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierLinkFinder;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierMagicLinks;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;

@Component
public class CheckAlgorithm530 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 530;
  private static final String RFC_PARAMETER = "rfc";
  private static final String RFC_PREFIX = "RFC";

  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm530(final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final WPCleanerConfiguration configuration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final List<MagicLinkElement> rfcs =
        new IdentifierMagicLinks(
                MagicLinkType.RFC,
                RFC_PARAMETER,
                WPCleanerParameter.RFC_IGNORE_TEMPLATES,
                configuration.getLines(WPCleanerParameter.RFC_TEMPLATES))
            .outsideParameterValues(analysis, configuration);
    final List<SuggestedIdentifierTemplate> templates =
        SuggestedIdentifierTemplate.of(configuration, WPCleanerParameter.RFC_TEMPLATES);
    final List<IdentifierInterwiki> interwikis =
        IdentifierInterwiki.of(configuration, WPCleanerParameter.RFC_INTERWIKIS, RFC_PREFIX);
    return rfcs.stream()
        .map(
            rfc ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    rfc.begin(),
                    rfc.end(),
                    IdentifierLinkFinder.toReplacements(
                        Stream.concat(
                                templates.stream().map(template -> template.build(rfc.number())),
                                interwikis.stream().map(interwiki -> interwiki.build(rfc.number())))
                            .toList())))
        .toList();
  }
}
