package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

@Component
public class IsbnScanner {

  private static final List<String> DEFAULT_ISBN_TEMPLATES = List.of("ISBN|1");
  private static final String DEFAULT_PARAMETER = "1";
  private static final String PARAMETER_SEPARATOR = ",";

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
            configuration.getLines(WPCleanerParameter.ISBN_IGNORE_TEMPLATES).stream()
                .map(ConfigurationParser::splitLine)
                .flatMap(line -> IgnoredIdentifierTemplate.of(analysis, line).stream())
                .toList());
    final List<IsbnElement> isbns = new ArrayList<>();
    isbns.addAll(scanIsbnTemplates(analysis, configuration, templateScanner));
    isbns.addAll(scanHelpNeededTemplates(analysis, configuration, templateScanner));
    for (final TemplateElement template : analysis.getTemplates()) {
      templateScanner.scanIsbnParameters(template).stream()
          .filter(isbn -> isbns.stream().noneMatch(found -> found.begin() == isbn.begin()))
          .forEach(isbns::add);
    }
    final IsbnTextScanner textScanner =
        new IsbnTextScanner(
            analysis,
            configuration.getLines(WPCleanerParameter.ISBN_IGNORE_INCORRECT_TEMPLATES).stream()
                .map(ConfigurationParser::splitLine)
                .flatMap(line -> IgnoredIdentifierTemplate.ofIncorrect(analysis, line).stream())
                .toList(),
            isbns,
            configuration
                .getString(WPCleanerParameter.ISBN_CHECK_EAN)
                .map(Boolean::parseBoolean)
                .orElse(true),
            ranges);
    return textScanner.scan().stream().sorted(Comparator.comparingInt(Element::begin)).toList();
  }

  private static List<IsbnElement> scanIsbnTemplates(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final IsbnTemplateScanner templateScanner) {
    final List<String> isbnTemplates =
        configuration.getString(WPCleanerParameter.ISBN_TEMPLATES).isPresent()
            ? configuration.getLines(WPCleanerParameter.ISBN_TEMPLATES)
            : DEFAULT_ISBN_TEMPLATES;
    final List<IsbnElement> isbns = new ArrayList<>();
    for (final String line : isbnTemplates) {
      final List<String> fields = ConfigurationParser.splitLine(line);
      final List<String> parameters =
          fields.size() > 1
              ? Arrays.asList(fields.get(1).split(PARAMETER_SEPARATOR))
              : List.of(DEFAULT_PARAMETER);
      for (final TemplateElement template : findTemplates(analysis, fields.getFirst())) {
        parameters.stream()
            .filter(parameter -> !parameter.isEmpty())
            .forEach(
                parameter -> isbns.addAll(templateScanner.scanIsbnTemplate(template, parameter)));
      }
    }
    return isbns;
  }

  private static List<IsbnElement> scanHelpNeededTemplates(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final IsbnTemplateScanner templateScanner) {
    final List<IsbnElement> isbns = new ArrayList<>();
    for (final String line :
        configuration.getLines(WPCleanerParameter.ISBN_HELP_NEEDED_TEMPLATES)) {
      final List<String> fields = ConfigurationParser.splitLine(line);
      final String parameter =
          fields.size() > 1 && !fields.get(1).isEmpty() ? fields.get(1) : DEFAULT_PARAMETER;
      for (final TemplateElement template : findTemplates(analysis, fields.getFirst())) {
        isbns.addAll(templateScanner.scanHelpNeededTemplate(template, parameter));
      }
    }
    return isbns;
  }

  private static List<TemplateElement> findTemplates(
      final PageAnalysis analysis, final String name) {
    final Optional<PageTitle> title = analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id);
    return analysis.getTemplates().stream()
        .filter(template -> title.filter(template.title()::equals).isPresent())
        .toList();
  }
}
