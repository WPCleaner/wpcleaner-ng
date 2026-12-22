package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a108;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierHelpRequest;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierHelpRequests;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierIgnoreRules;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnElement;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnScanner;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm108 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 108;
  static final String PARAMETER_REASON = "reason";
  static final String PARAMETER_REASON_CHECKSUM = "reason_checksum";

  private final IssnScanner issnScanner;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final IdentifierHelpRequests identifierHelpRequests;

  public CheckAlgorithm108(
      final IssnScanner issnScanner,
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final IdentifierHelpRequests identifierHelpRequests) {
    this.issnScanner = issnScanner;
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.identifierHelpRequests = identifierHelpRequests;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final WPCleanerConfiguration wpcleanerConfiguration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER);
    final Optional<String> reasonPattern =
        configuration
            .getString(PARAMETER_REASON_CHECKSUM)
            .or(() -> configuration.getString(PARAMETER_REASON));
    final IdentifierIgnoreRules ignoreRules =
        new IdentifierIgnoreRules(analysis, wpcleanerConfiguration);
    final IdentifierHelpRequest helpRequest = identifierHelpRequests.issn(analysis.getWiki());
    final List<CheckError> errors = new ArrayList<>();
    for (final IssnElement issn : issnScanner.scan(analysis)) {
      if (issn.valid()) {
        final Optional<Character> wrongChecksum = findWrongChecksum(issn.number());
        if (wrongChecksum.isPresent() && !ignoreRules.isIgnored(issn.begin(), issn.template())) {
          final Optional<String> reason =
              reasonPattern.map(
                  pattern ->
                      MessageFormat.format(
                          pattern,
                          String.valueOf(wrongChecksum.get()),
                          String.valueOf(issn.number().charAt(IssnElement.ISSN_LENGTH - 1))));
          errors.add(
              new CheckError(
                  ALGORITHM_NUMBER,
                  issn.begin(),
                  issn.end(),
                  helpRequest.replacements(
                      issn, analysis.getText().substring(issn.begin(), issn.end()), reason)));
        }
      }
    }
    return List.copyOf(errors);
  }

  private static Optional<Character> findWrongChecksum(final String number) {
    return IssnElement.computeChecksum(number)
        .filter(checksum -> checksum != number.charAt(number.length() - 1));
  }
}
