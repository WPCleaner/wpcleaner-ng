package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a528;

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
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierParameterValues;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;

@Component
public class CheckAlgorithm528 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 528;
  private static final String PMID_PARAMETER = "pmid";
  private static final String PMID_PREFIX = "PMID";

  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm528(final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<MagicLinkElement> pmids =
        analysis.getMagicLinks().stream()
            .filter(link -> link.type() == MagicLinkType.PMID)
            .toList();
    if (pmids.isEmpty()) {
      return List.of();
    }
    final WPCleanerConfiguration configuration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final IdentifierParameterValues parameterValues =
        new IdentifierParameterValues(
            analysis,
            PMID_PARAMETER,
            IgnoredIdentifierTemplate.of(
                analysis, configuration, WPCleanerParameter.PMID_IGNORE_TEMPLATES),
            configuration.getLines(WPCleanerParameter.PMID_TEMPLATES));
    final List<SuggestedIdentifierTemplate> templates =
        SuggestedIdentifierTemplate.of(configuration, WPCleanerParameter.PMID_TEMPLATES);
    final List<IdentifierInterwiki> interwikis =
        IdentifierInterwiki.of(configuration, WPCleanerParameter.PMID_INTERWIKIS, PMID_PREFIX);
    return pmids.stream()
        .filter(pmid -> !parameterValues.contains(pmid.begin()))
        .map(
            pmid ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    pmid.begin(),
                    pmid.end(),
                    IdentifierLinkFinder.toReplacements(
                        Stream.concat(
                                templates.stream().map(template -> template.build(pmid.number())),
                                interwikis.stream()
                                    .map(interwiki -> interwiki.build(pmid.number())))
                            .toList())))
        .toList();
  }
}
