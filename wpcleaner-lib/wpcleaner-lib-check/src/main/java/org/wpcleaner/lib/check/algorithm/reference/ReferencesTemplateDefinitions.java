package org.wpcleaner.lib.check.algorithm.reference;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;

public record ReferencesTemplateDefinitions(Map<PageTitle, List<String>> groupArguments) {

  private static final Pattern ARGUMENTS_SEPARATOR = Pattern.compile(",");
  private static final String QUOTE = "\"";

  public ReferencesTemplateDefinitions {
    groupArguments = Map.copyOf(groupArguments);
  }

  public static ReferencesTemplateDefinitions of(
      final PageAnalysis analysis, final List<String> lines) {
    final Map<PageTitle, List<String>> groupArguments = new HashMap<>();
    lines.stream()
        .map(ConfigurationParser::splitLine)
        .forEach(
            elements ->
                analysis
                    .normalizeTitle(elements.getFirst().trim(), CommonNamespaces.TEMPLATE.id)
                    .ifPresent(
                        title ->
                            groupArguments.putIfAbsent(
                                title,
                                elements.size() > 1
                                    ? splitArguments(elements.get(1))
                                    : List.of())));
    return new ReferencesTemplateDefinitions(groupArguments);
  }

  private static List<String> splitArguments(final String arguments) {
    return ARGUMENTS_SEPARATOR
        .splitAsStream(arguments)
        .map(String::trim)
        .filter(argument -> !argument.isEmpty())
        .toList();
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
