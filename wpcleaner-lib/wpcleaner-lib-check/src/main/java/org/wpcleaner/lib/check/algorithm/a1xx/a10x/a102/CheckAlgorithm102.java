package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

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
import org.wpcleaner.lib.check.algorithm.identifier.ConfiguredIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierIgnoreRules;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierLinkFinder;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierSuggestions;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplates;

@Component
public class CheckAlgorithm102 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 102;

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final SuggestedIdentifierTemplates suggestedTemplates;
  private final ConfiguredIdentifierTemplates configuredTemplates;

  public CheckAlgorithm102(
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
    final WPCleanerConfiguration configuration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final PmidCorrections corrections =
        new PmidCorrections(
            suggestedTemplates.of(analysis.getWiki(), WPCleanerParameter.PMID_TEMPLATES));
    final IdentifierIgnoreRules ignoreRules = new IdentifierIgnoreRules(analysis, configuration);
    final IdentifierLinkFinder linkFinder = new IdentifierLinkFinder(analysis);
    return PmidScanner.scan(analysis, configuredTemplates).stream()
        .map(
            pmid ->
                findIncorrectPmid(analysis, pmid, corrections, ignoreRules)
                    .or(
                        () ->
                            linkFinder.findExternalLink(
                                pmid, corrections.of(pmid), ALGORITHM_NUMBER)))
        .flatMap(Optional::stream)
        .toList();
  }

  private static Optional<CheckError> findIncorrectPmid(
      final PageAnalysis analysis,
      final PmidElement pmid,
      final PmidCorrections corrections,
      final IdentifierIgnoreRules ignoreRules) {
    if (pmid.correct() || !pmid.valid() || ignoreRules.isIgnored(pmid.begin(), pmid.template())) {
      return Optional.empty();
    }
    final String pmidText = analysis.getText().substring(pmid.begin(), pmid.end());
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            pmid.begin(),
            pmid.end(),
            IdentifierSuggestions.distinct(
                IdentifierLinkFinder.toReplacements(
                    corrections.of(pmid).stream()
                        .filter(correction -> !correction.equals(pmidText))
                        .toList()))));
  }
}
