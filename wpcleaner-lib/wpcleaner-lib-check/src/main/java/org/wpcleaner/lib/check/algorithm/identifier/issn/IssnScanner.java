package org.wpcleaner.lib.check.algorithm.identifier.issn;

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
public class IssnScanner {

  private static final List<String> DEFAULT_ISSN_TEMPLATES = List.of("ISSN|1");
  private static final String DEFAULT_PARAMETER = "1";
  private static final String PARAMETER_SEPARATOR = ",";

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final PageAnalysisCacheKey<List<IssnElement>> cachedIssns =
      new PageAnalysisCacheKey<>(this::findIssns);

  IssnScanner(final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
  }

  public List<IssnElement> scan(final PageAnalysis analysis) {
    return analysis.getCached(cachedIssns);
  }

  private List<IssnElement> findIssns(final PageAnalysis analysis) {
    final WPCleanerConfiguration configuration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final IssnTemplateScanner templateScanner =
        new IssnTemplateScanner(
            analysis,
            configuration.getLines(WPCleanerParameter.ISSN_IGNORE_TEMPLATES).stream()
                .map(ConfigurationParser::splitLine)
                .flatMap(line -> IgnoredIdentifierTemplate.of(analysis, line).stream())
                .toList(),
            IssnFormattingTemplate.of(
                analysis, configuration.getLines(WPCleanerParameter.ISSN_AUTO_DASH_TEMPLATES)),
            IssnFormattingTemplate.of(
                analysis, configuration.getLines(WPCleanerParameter.ISSN_AUTO_FORMAT_TEMPLATES)));
    final List<IssnElement> issns = new ArrayList<>();
    issns.addAll(scanIssnTemplates(analysis, configuration, templateScanner));
    issns.addAll(scanHelpNeededTemplates(analysis, configuration, templateScanner));
    for (final TemplateElement template : analysis.getTemplates()) {
      templateScanner.scanIssnParameters(template).stream()
          .filter(issn -> issns.stream().noneMatch(found -> found.begin() == issn.begin()))
          .forEach(issns::add);
    }
    final IssnTextScanner textScanner =
        new IssnTextScanner(
            analysis,
            configuration.getLines(WPCleanerParameter.ISSN_IGNORE_INCORRECT_TEMPLATES).stream()
                .map(ConfigurationParser::splitLine)
                .flatMap(line -> IgnoredIdentifierTemplate.ofIncorrect(analysis, line).stream())
                .toList(),
            issns);
    return textScanner.scan().stream().sorted(Comparator.comparingInt(Element::begin)).toList();
  }

  private static List<IssnElement> scanIssnTemplates(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final IssnTemplateScanner templateScanner) {
    final List<String> issnTemplates =
        configuration.getString(WPCleanerParameter.ISSN_TEMPLATES).isPresent()
            ? configuration.getLines(WPCleanerParameter.ISSN_TEMPLATES)
            : DEFAULT_ISSN_TEMPLATES;
    final List<IssnElement> issns = new ArrayList<>();
    for (final String line : issnTemplates) {
      final List<String> fields = ConfigurationParser.splitLine(line);
      final List<String> parameters =
          fields.size() > 1
              ? Arrays.asList(fields.get(1).split(PARAMETER_SEPARATOR))
              : List.of(DEFAULT_PARAMETER);
      for (final TemplateElement template : findTemplates(analysis, fields.getFirst())) {
        parameters.stream()
            .filter(parameter -> !parameter.isEmpty())
            .forEach(
                parameter -> issns.addAll(templateScanner.scanIssnTemplate(template, parameter)));
      }
    }
    return issns;
  }

  private static List<IssnElement> scanHelpNeededTemplates(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final IssnTemplateScanner templateScanner) {
    final List<IssnElement> issns = new ArrayList<>();
    for (final String line :
        configuration.getLines(WPCleanerParameter.ISSN_HELP_NEEDED_TEMPLATES)) {
      final List<String> fields = ConfigurationParser.splitLine(line);
      final String parameter =
          fields.size() > 1 && !fields.get(1).isEmpty() ? fields.get(1) : DEFAULT_PARAMETER;
      for (final TemplateElement template : findTemplates(analysis, fields.getFirst())) {
        issns.addAll(templateScanner.scanHelpNeededTemplate(template, parameter));
      }
    }
    return issns;
  }

  private static List<TemplateElement> findTemplates(
      final PageAnalysis analysis, final String name) {
    final Optional<PageTitle> title = analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id);
    return analysis.getTemplates().stream()
        .filter(template -> title.filter(template.title()::equals).isPresent())
        .toList();
  }
}
