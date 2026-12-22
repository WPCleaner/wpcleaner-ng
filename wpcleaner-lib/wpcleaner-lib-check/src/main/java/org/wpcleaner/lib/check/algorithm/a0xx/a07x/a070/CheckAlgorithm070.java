package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a070;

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
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnScanner;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnSuggestions;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnValues;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.NumberPrefix;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm070 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 70;
  static final String PARAMETER_REASON = "reason";

  private final IsbnScanner isbnScanner;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final IdentifierHelpRequests identifierHelpRequests;

  public CheckAlgorithm070(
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
    final Optional<String> reasonPattern =
        checkWikiRepository
            .getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER)
            .getString(PARAMETER_REASON);
    final IdentifierIgnoreRules ignoreRules =
        new IdentifierIgnoreRules(analysis, wpcleanerConfiguration);
    final IdentifierHelpRequest helpRequest = identifierHelpRequests.isbn(analysis.getWiki());
    final List<CheckError> errors = new ArrayList<>();
    for (final IsbnElement isbn : isbnScanner.scan(analysis)) {
      if (hasWrongLength(isbn) && !ignoreRules.isIgnored(isbn.begin(), isbn.template())) {
        final Optional<String> reason =
            reasonPattern.map(
                pattern -> MessageFormat.format(pattern, Integer.toString(isbn.number().length())));
        final List<Replacement> replacements = new ArrayList<>(IsbnSuggestions.of(isbn));
        replacements.addAll(
            helpRequest.replacements(
                isbn, analysis.getText().substring(isbn.begin(), isbn.end()), reason));
        errors.add(new CheckError(ALGORITHM_NUMBER, isbn.begin(), isbn.end(), replacements));
      }
    }
    return List.copyOf(errors);
  }

  private static boolean hasWrongLength(final IsbnElement isbn) {
    return isbn.valid()
        && !isbn.number().isEmpty()
        && !IsbnValues.hasIsbnLength(isbn.number())
        && (isbn.correct() || !NumberPrefix.isPrefixed(isbn.number()));
  }
}
