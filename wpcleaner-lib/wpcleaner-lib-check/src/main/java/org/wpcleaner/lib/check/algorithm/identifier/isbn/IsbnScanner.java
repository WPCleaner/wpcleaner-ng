package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.algorithm.identifier.ConfiguredIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateScanner;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

@Component
public class IsbnScanner {

  private static final String ISBN_PARAMETER = "isbn";

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final ConfiguredIdentifierTemplates configuredTemplates;
  private final IsbnRanges ranges;
  private final PageAnalysisCacheKey<List<IsbnElement>> cachedIsbns =
      new PageAnalysisCacheKey<>(this::findIsbns);

  IsbnScanner(
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final ConfiguredIdentifierTemplates configuredTemplates,
      final IsbnRanges ranges) {
    this.wpcleanerRepository = wpcleanerRepository;
    this.configuredTemplates = configuredTemplates;
    this.ranges = ranges;
  }

  public List<IsbnElement> scan(final PageAnalysis analysis) {
    return analysis.getCached(cachedIsbns);
  }

  private List<IsbnElement> findIsbns(final PageAnalysis analysis) {
    final WikiDefinition wiki = analysis.getWiki();
    final WPCleanerConfiguration configuration = wpcleanerRepository.getConfiguration(wiki);
    final List<IgnoredIdentifierTemplate> ignoredTemplates =
        configuredTemplates.ignoredTemplates(wiki, WPCleanerParameter.ISBN_IGNORE_TEMPLATES);
    final IsbnTemplateScanner valueScanner = new IsbnTemplateScanner(analysis, ignoredTemplates);
    final List<IsbnElement> isbns =
        IdentifierTemplates.scan(
            analysis,
            new IdentifierTemplateScanner<>(
                ISBN_PARAMETER, ignoredTemplates, valueScanner::scanValue),
            configuredTemplates.templates(wiki, WPCleanerParameter.ISBN_TEMPLATES),
            configuredTemplates.helpNeededTemplates(
                wiki, WPCleanerParameter.ISBN_HELP_NEEDED_TEMPLATES));
    final IsbnTextScanner textScanner =
        new IsbnTextScanner(
            analysis,
            configuredTemplates.ignoredIncorrectTemplates(
                wiki, WPCleanerParameter.ISBN_IGNORE_INCORRECT_TEMPLATES),
            isbns,
            configuration
                .getString(WPCleanerParameter.ISBN_CHECK_EAN)
                .map(Boolean::parseBoolean)
                .orElse(true),
            ranges);
    return textScanner.scan().stream().sorted(Comparator.comparingInt(Element::begin)).toList();
  }
}
