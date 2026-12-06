package org.wpcleaner.lib.check.algorithm.identifier.issn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;

record IssnFormattingTemplate(PageTitle title, String parameter) {

  static List<IssnFormattingTemplate> of(final PageAnalysis analysis, final List<String> lines) {
    return lines.stream()
        .map(ConfigurationParser::splitLine)
        .filter(fields -> fields.size() > 1)
        .flatMap(
            fields ->
                analysis.normalizeTitle(fields.getFirst(), CommonNamespaces.TEMPLATE.id).stream()
                    .map(title -> new IssnFormattingTemplate(title, fields.get(1).trim())))
        .toList();
  }

  static boolean matches(
      final List<IssnFormattingTemplate> templates,
      final TemplateElement template,
      final String parameter) {
    return templates.stream()
        .anyMatch(
            formatting ->
                formatting.title().equals(template.title())
                    && formatting.parameter().equals(parameter));
  }
}
