package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

final class PmidScanner {

  private static final String DEFAULT_PARAMETER = "1";
  private static final String PARAMETER_SEPARATOR = ",";

  private PmidScanner() {}

  static List<PmidElement> scan(
      final PageAnalysis analysis, final WPCleanerConfiguration configuration) {
    final PmidTemplateScanner templateScanner =
        new PmidTemplateScanner(
            analysis,
            configuration.getLines(WPCleanerParameter.PMID_IGNORE_TEMPLATES).stream()
                .map(ConfigurationParser::splitLine)
                .flatMap(line -> IgnoredIdentifierTemplate.of(analysis, line).stream())
                .toList());
    final List<PmidElement> pmids =
        new ArrayList<>(scanPmidTemplates(analysis, configuration, templateScanner));
    for (final TemplateElement template : analysis.getTemplates()) {
      templateScanner.scanPmidParameters(template).stream()
          .filter(pmid -> pmids.stream().noneMatch(found -> found.begin() == pmid.begin()))
          .forEach(pmids::add);
    }
    return new PmidTextScanner(analysis, pmids)
        .scan().stream().sorted(Comparator.comparingInt(Element::begin)).toList();
  }

  private static List<PmidElement> scanPmidTemplates(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final PmidTemplateScanner templateScanner) {
    final List<PmidElement> pmids = new ArrayList<>();
    for (final String line : configuration.getLines(WPCleanerParameter.PMID_TEMPLATES)) {
      final List<String> fields = ConfigurationParser.splitLine(line);
      final List<String> parameters =
          fields.size() > 1
              ? Arrays.asList(fields.get(1).split(PARAMETER_SEPARATOR))
              : List.of(DEFAULT_PARAMETER);
      for (final TemplateElement template : findTemplates(analysis, fields.getFirst())) {
        parameters.stream()
            .filter(parameter -> !parameter.isEmpty())
            .forEach(
                parameter -> pmids.addAll(templateScanner.scanPmidTemplate(template, parameter)));
      }
    }
    return pmids;
  }

  private static List<TemplateElement> findTemplates(
      final PageAnalysis analysis, final String name) {
    final Optional<PageTitle> title = analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id);
    return analysis.getTemplates().stream()
        .filter(template -> title.filter(template.title()::equals).isPresent())
        .toList();
  }
}
