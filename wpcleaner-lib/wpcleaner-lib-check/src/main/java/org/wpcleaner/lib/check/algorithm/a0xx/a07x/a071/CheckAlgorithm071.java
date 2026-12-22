package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a071;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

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
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnScanner;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnValues;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm071 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 71;
  static final String PARAMETER_REASON = "reason";

  private static final char UPPER_CASE_X = 'X';

  private final IsbnScanner isbnScanner;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final IdentifierHelpRequests identifierHelpRequests;

  public CheckAlgorithm071(
      final IsbnScanner isbnScanner,
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final IdentifierHelpRequests identifierHelpRequests) {
    this.isbnScanner = isbnScanner;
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
    final Optional<String> reason =
        checkWikiRepository
            .getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER)
            .getString(PARAMETER_REASON);
    final IdentifierIgnoreRules ignoreRules =
        new IdentifierIgnoreRules(analysis, wpcleanerConfiguration);
    final IdentifierHelpRequest helpRequest = identifierHelpRequests.isbn(analysis.getWiki());
    final List<CheckError> errors = new ArrayList<>();
    for (final IsbnElement isbn : isbnScanner.scan(analysis)) {
      if (isbn.valid()
          && hasMisplacedX(isbn.number())
          && !ignoreRules.isIgnored(isbn.begin(), isbn.template())) {
        errors.add(
            new CheckError(
                ALGORITHM_NUMBER,
                isbn.begin(),
                isbn.end(),
                helpRequest.replacements(
                    isbn, analysis.getText().substring(isbn.begin(), isbn.end()), reason)));
      }
    }
    return List.copyOf(errors);
  }

  private static boolean hasMisplacedX(final String number) {
    final int xIndex = number.indexOf(UPPER_CASE_X);
    return xIndex >= 0
        && (xIndex != IsbnValues.ISBN_10_LENGTH - 1
            || number.length() != IsbnValues.ISBN_10_LENGTH);
  }
}
