package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a107;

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
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierHelpRequest;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierHelpRequests;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierIgnoreRules;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnElement;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnScanner;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnSuggestions;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm107 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 107;
  static final String PARAMETER_REASON = "reason";

  private final IssnScanner issnScanner;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final IdentifierHelpRequests identifierHelpRequests;

  public CheckAlgorithm107(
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
    final Optional<String> reasonPattern =
        checkWikiRepository
            .getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER)
            .getString(PARAMETER_REASON);
    final IdentifierIgnoreRules ignoreRules =
        new IdentifierIgnoreRules(analysis, wpcleanerConfiguration);
    final IdentifierHelpRequest helpRequest = identifierHelpRequests.issn(analysis.getWiki());
    final List<CheckError> errors = new ArrayList<>();
    for (final IssnElement issn : issnScanner.scan(analysis)) {
      if (hasWrongLength(issn) && !ignoreRules.isIgnored(issn.begin(), issn.template())) {
        final String issnText = analysis.getText().substring(issn.begin(), issn.end());
        final Optional<String> reason =
            reasonPattern.map(
                pattern -> MessageFormat.format(pattern, Integer.toString(issn.number().length())));
        final List<Replacement> replacements = new ArrayList<>(IssnSuggestions.of(issn));
        replacements.addAll(helpRequest.replacements(issn, issnText, reason));
        errors.add(new CheckError(ALGORITHM_NUMBER, issn.begin(), issn.end(), replacements));
      }
    }
    return List.copyOf(errors);
  }

  private static boolean hasWrongLength(final IssnElement issn) {
    return issn.valid()
        && !issn.number().isEmpty()
        && issn.number().length() != IssnElement.ISSN_LENGTH;
  }
}
