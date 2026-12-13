package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;

public final class IdentifierTemplates {

  private static final String DEFAULT_PARAMETER = "1";
  private static final String PARAMETER_SEPARATOR = ",";

  private IdentifierTemplates() {}

  public static <E extends IdentifierElement> List<E> scan(
      final PageAnalysis analysis,
      final IdentifierTemplateScanner<E> templateScanner,
      final List<String> templateLines,
      final List<String> helpNeededTemplateLines) {
    final List<E> templateIdentifiers = new ArrayList<>();
    templateIdentifiers.addAll(
        scanTemplates(analysis, templateLines, templateScanner::scanIdentifierTemplate));
    templateIdentifiers.addAll(
        scanHelpNeededTemplates(
            analysis, helpNeededTemplateLines, templateScanner::scanHelpNeededTemplate));
    return scanParameters(analysis, templateIdentifiers, templateScanner::scanIdentifierParameters);
  }

  private static <E> List<E> scanTemplates(
      final PageAnalysis analysis,
      final List<String> lines,
      final BiFunction<TemplateElement, String, List<E>> templateScanner) {
    final List<E> identifiers = new ArrayList<>();
    for (final String line : lines) {
      final List<String> fields = ConfigurationParser.splitLine(line);
      final List<String> parameters =
          fields.size() > 1
              ? Arrays.asList(fields.get(1).split(PARAMETER_SEPARATOR))
              : List.of(DEFAULT_PARAMETER);
      for (final TemplateElement template : findTemplates(analysis, fields.getFirst())) {
        parameters.stream()
            .filter(parameter -> !parameter.isEmpty())
            .forEach(parameter -> identifiers.addAll(templateScanner.apply(template, parameter)));
      }
    }
    return identifiers;
  }

  private static <E> List<E> scanHelpNeededTemplates(
      final PageAnalysis analysis,
      final List<String> lines,
      final BiFunction<TemplateElement, String, List<E>> templateScanner) {
    final List<E> identifiers = new ArrayList<>();
    for (final String line : lines) {
      final List<String> fields = ConfigurationParser.splitLine(line);
      final String parameter =
          fields.size() > 1 && !fields.get(1).isEmpty() ? fields.get(1) : DEFAULT_PARAMETER;
      for (final TemplateElement template : findTemplates(analysis, fields.getFirst())) {
        identifiers.addAll(templateScanner.apply(template, parameter));
      }
    }
    return identifiers;
  }

  private static <E extends IdentifierElement> List<E> scanParameters(
      final PageAnalysis analysis,
      final List<E> templateIdentifiers,
      final Function<TemplateElement, List<E>> parameterScanner) {
    final List<E> identifiers = new ArrayList<>(templateIdentifiers);
    for (final TemplateElement template : analysis.getTemplates()) {
      parameterScanner.apply(template).stream()
          .filter(
              identifier ->
                  identifiers.stream().noneMatch(found -> found.begin() == identifier.begin()))
          .forEach(identifiers::add);
    }
    return identifiers;
  }

  private static List<TemplateElement> findTemplates(
      final PageAnalysis analysis, final String name) {
    final Optional<PageTitle> title = analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id);
    return analysis.getTemplates().stream()
        .filter(template -> title.filter(template.title()::equals).isPresent())
        .toList();
  }
}
