package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a072;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnElement;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnHelpRequest;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnIgnoreRules;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnRanges;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnScanner;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnValues;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm072 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 72;
  static final String PARAMETER_REASON = "reason";
  static final String PARAMETER_REASON_CHECKSUM = "reason_checksum";
  static final String PARAMETER_REASON_NO_RANGE = "reason_no_range";
  static final String PARAMETER_REASON_RESERVED = "reason_reserved";

  private final IsbnScanner isbnScanner;
  private final IsbnRanges isbnRanges;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm072(
      final IsbnScanner isbnScanner,
      final IsbnRanges isbnRanges,
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.isbnScanner = isbnScanner;
    this.isbnRanges = isbnRanges;
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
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
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final IsbnIgnoreRules ignoreRules = new IsbnIgnoreRules(analysis, wpcleanerConfiguration);
    final IsbnHelpRequest helpRequest = new IsbnHelpRequest(wpcleanerConfiguration);
    final List<CheckError> errors = new ArrayList<>();
    for (final IsbnElement isbn : isbnScanner.scan(analysis)) {
      if (isbn.valid() && isbn.number().length() == IsbnValues.ISBN_10_LENGTH) {
        final Optional<Isbn10Problem> problem = findProblem(isbn.number());
        if (problem.isPresent() && !ignoreRules.isIgnored(isbn)) {
          errors.add(
              new CheckError(
                  ALGORITHM_NUMBER,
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

  private Optional<Isbn10Problem> findProblem(final String number) {
    if (findWrongChecksum(number).isPresent()) {
      return Optional.of(Isbn10Problem.CHECKSUM);
    }
    return switch (isbnRanges.findIsbn10Status(number)) {
      case UNKNOWN -> Optional.of(Isbn10Problem.NO_RANGE);
      case RESERVED -> Optional.of(Isbn10Problem.RESERVED);
      case ASSIGNED -> Optional.empty();
    };
  }

  private static Optional<String> findReason(
      final Isbn10Problem problem,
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
                          String.valueOf(number.charAt(IsbnValues.ISBN_10_LENGTH - 1))));
      case NO_RANGE -> configuration.getString(PARAMETER_REASON_NO_RANGE);
      case RESERVED -> configuration.getString(PARAMETER_REASON_RESERVED);
    };
  }

  private static Optional<Character> findWrongChecksum(final String number) {
    return IsbnElement.computeChecksum(number)
        .filter(checksum -> checksum != number.charAt(IsbnValues.ISBN_10_LENGTH - 1));
  }

  private enum Isbn10Problem {
    CHECKSUM,
    NO_RANGE,
    RESERVED
  }
}
