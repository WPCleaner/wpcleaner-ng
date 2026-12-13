package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

@Component
public class IsbnScanner {

  private static final List<String> DEFAULT_ISBN_TEMPLATES = List.of("ISBN|1");

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final IsbnRanges ranges;
  private final PageAnalysisCacheKey<List<IsbnElement>> cachedIsbns =
      new PageAnalysisCacheKey<>(this::findIsbns);

  IsbnScanner(final WPCleanerConfigurationRepository wpcleanerRepository, final IsbnRanges ranges) {
    this.wpcleanerRepository = wpcleanerRepository;
    this.ranges = ranges;
  }

  public List<IsbnElement> scan(final PageAnalysis analysis) {
    return analysis.getCached(cachedIsbns);
  }

  private List<IsbnElement> findIsbns(final PageAnalysis analysis) {
    final WPCleanerConfiguration configuration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final IsbnTemplateScanner templateScanner =
        new IsbnTemplateScanner(
            analysis,
            IgnoredIdentifierTemplate.of(
                analysis, configuration, WPCleanerParameter.ISBN_IGNORE_TEMPLATES));
    final List<IsbnElement> templateIsbns = new ArrayList<>();
    templateIsbns.addAll(
        IdentifierTemplates.scanTemplates(
            analysis,
            configuration.getString(WPCleanerParameter.ISBN_TEMPLATES).isPresent()
                ? configuration.getLines(WPCleanerParameter.ISBN_TEMPLATES)
                : DEFAULT_ISBN_TEMPLATES,
            templateScanner::scanIsbnTemplate));
    templateIsbns.addAll(
        IdentifierTemplates.scanHelpNeededTemplates(
            analysis,
            configuration.getLines(WPCleanerParameter.ISBN_HELP_NEEDED_TEMPLATES),
            templateScanner::scanHelpNeededTemplate));
    final List<IsbnElement> isbns =
        IdentifierTemplates.scanParameters(
            analysis, templateIsbns, templateScanner::scanIsbnParameters);
    final IsbnTextScanner textScanner =
        new IsbnTextScanner(
            analysis,
            IgnoredIdentifierTemplate.ofIncorrect(
                analysis, configuration, WPCleanerParameter.ISBN_IGNORE_INCORRECT_TEMPLATES),
            isbns,
            configuration
                .getString(WPCleanerParameter.ISBN_CHECK_EAN)
                .map(Boolean::parseBoolean)
                .orElse(true),
            ranges);
    return textScanner.scan().stream().sorted(Comparator.comparingInt(Element::begin)).toList();
  }
}
