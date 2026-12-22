package org.wpcleaner.lib.check.algorithm.identifier.isbn;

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
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierHelpRequest;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierHelpRequests;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierIgnoreRules;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class IsbnNumberAnalyzer {

  static final String PARAMETER_REASON = "reason";
  static final String PARAMETER_REASON_CHECKSUM = "reason_checksum";
  static final String PARAMETER_REASON_NO_RANGE = "reason_no_range";
  static final String PARAMETER_REASON_RESERVED = "reason_reserved";

  private final IsbnScanner isbnScanner;
  private final IsbnRanges isbnRanges;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final IdentifierHelpRequests identifierHelpRequests;

  public IsbnNumberAnalyzer(
      final IsbnScanner isbnScanner,
      final IsbnRanges isbnRanges,
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final IdentifierHelpRequests identifierHelpRequests) {
    this.isbnScanner = isbnScanner;
    this.isbnRanges = isbnRanges;
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.identifierHelpRequests = identifierHelpRequests;
  }

  public List<CheckError> analyze(
      final PageAnalysis analysis, final int algorithmNumber, final int length) {
    final WPCleanerConfiguration wpcleanerConfiguration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), algorithmNumber);
    final IdentifierIgnoreRules ignoreRules =
        new IdentifierIgnoreRules(analysis, wpcleanerConfiguration);
    final IdentifierHelpRequest helpRequest = identifierHelpRequests.isbn(analysis.getWiki());
    final List<CheckError> errors = new ArrayList<>();
    for (final IsbnElement isbn : isbnScanner.scan(analysis)) {
      if (isbn.valid() && isbn.number().length() == length) {
        final Optional<IsbnProblem> problem = findProblem(isbn.number());
        if (problem.isPresent() && !ignoreRules.isIgnored(isbn.begin(), isbn.template())) {
          errors.add(
              new CheckError(
                  algorithmNumber,
                  isbn.begin(),
                  isbn.end(),
                  helpRequest.replacements(
                      isbn,
                      analysis.getText().substring(isbn.begin(), isbn.end()),
                      findReason(problem.get(), isbn.number(), configuration))));
        }
      }
    }
    return List.copyOf(errors);
  }

  private Optional<IsbnProblem> findProblem(final String number) {
    if (findWrongChecksum(number).isPresent()) {
      return Optional.of(IsbnProblem.CHECKSUM);
    }
    final IsbnRangeStatus status =
        number.length() == IsbnValues.ISBN_10_LENGTH
            ? isbnRanges.findIsbn10Status(number)
            : isbnRanges.findIsbn13Status(number);
    return switch (status) {
      case UNKNOWN -> Optional.of(IsbnProblem.NO_RANGE);
      case RESERVED -> Optional.of(IsbnProblem.RESERVED);
      case ASSIGNED -> Optional.empty();
    };
  }

  private static Optional<String> findReason(
      final IsbnProblem problem,
      final String number,
      final CheckAlgorithmConfiguration configuration) {
    return switch (problem) {
      case CHECKSUM ->
          configuration
              .getString(PARAMETER_REASON_CHECKSUM)
              .or(() -> configuration.getString(PARAMETER_REASON))
              .map(
                  pattern ->
                      MessageFormat.format(
                          pattern,
                          String.valueOf(findWrongChecksum(number).orElseThrow()),
                          String.valueOf(number.charAt(number.length() - 1))));
      case NO_RANGE -> configuration.getString(PARAMETER_REASON_NO_RANGE);
      case RESERVED -> configuration.getString(PARAMETER_REASON_RESERVED);
    };
  }

  private static Optional<Character> findWrongChecksum(final String number) {
    return IsbnElement.computeChecksum(number)
        .filter(checksum -> checksum != number.charAt(number.length() - 1));
  }

  private enum IsbnProblem {
    CHECKSUM,
    NO_RANGE,
    RESERVED
  }
}
