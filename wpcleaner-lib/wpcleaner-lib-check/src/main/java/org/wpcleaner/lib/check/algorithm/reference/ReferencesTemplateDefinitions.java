package org.wpcleaner.lib.check.algorithm.reference;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;

public record ReferencesTemplateDefinitions(Map<PageTitle, List<String>> groupArguments) {

  private static final String QUOTE = "\"";

  public ReferencesTemplateDefinitions {
    groupArguments = Map.copyOf(groupArguments);
  }

  public static ReferencesTemplateDefinitions of(
      final List<String> lines, final PageTitleNormalizer titleNormalizer) {
    final Map<PageTitle, List<String>> groupArguments = new HashMap<>();
    lines.stream()
        .map(ConfigurationParser::splitLine)
        .forEach(
            elements ->
                titleNormalizer
                    .normalizeTemplateTitle(elements.getFirst())
                    .ifPresent(
                        title ->
                            groupArguments.putIfAbsent(
                                title,
                                elements.size() > 1
                                    ? ConfigurationParser.splitNames(elements.get(1))
                                    : List.of())));
    return new ReferencesTemplateDefinitions(groupArguments);
  }

  public boolean isEmpty() {
    return groupArguments.isEmpty();
  }

  public boolean contains(final TemplateElement template) {
    return groupArguments.containsKey(template.title());
  }

  public String findGroup(final TemplateElement template) {
    return groupArguments.getOrDefault(template.title(), List.of()).stream()
        .flatMap(argument -> IdentifierTemplateParameter.findValue(template, argument).stream())
        .findFirst()
        .map(ReferencesTemplateDefinitions::unquote)
        .orElse("");
  }

  private static String unquote(final String value) {
    final String trimmed = value.trim();
    if (trimmed.length() > 1 && trimmed.startsWith(QUOTE) && trimmed.endsWith(QUOTE)) {
      return trimmed.substring(1, trimmed.length() - 1).trim();
    }
    return trimmed;
  }
}
