package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

record ErrorConfiguration(
    List<Pattern> textsAfter,
    List<TextBefore> textsBefore,
    List<TemplateReplacement> templates,
    Map<String, List<TemplateTextParameter>> templateParameters,
    List<String> linksFirst,
    List<String> linksLast,
    Map<String, Set<String>> linksFull) {

  private static final String PARAMETER_TEXTS_AFTER = "texts_after";
  private static final String PARAMETER_TEXTS_BEFORE = "texts_before";
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String PARAMETER_TEMPLATE_PARAMS = "template_params";
  private static final String PARAMETER_LINKS_FIRST = "links_first";
  private static final String PARAMETER_LINKS_LAST = "links_last";
  private static final String PARAMETER_LINKS_FULL = "links_full";
  private static final String FIELD_TEXT = "text";
  private static final String FIELD_AUTOMATIC = "automatic";
  private static final String FIELD_PARAM = "param";
  private static final String FIELD_LINK = "link";
  private static final String FIELD_URL = "url";

  ErrorConfiguration {
    textsAfter = List.copyOf(textsAfter);
    textsBefore = List.copyOf(textsBefore);
    templates = List.copyOf(templates);
    templateParameters = Map.copyOf(templateParameters);
    linksFirst = List.copyOf(linksFirst);
    linksLast = List.copyOf(linksLast);
    linksFull = Map.copyOf(linksFull);
  }

  static ErrorConfiguration of(final CheckAlgorithmConfiguration configuration) {
    return new ErrorConfiguration(
        configuration.getUnsplitStrings(PARAMETER_TEXTS_AFTER).stream()
            .flatMap(expression -> compile(expression).stream())
            .toList(),
        configuration
            .getFieldValues(PARAMETER_TEXTS_BEFORE, List.of(FIELD_TEXT, FIELD_AUTOMATIC))
            .stream()
            .filter(fieldValues -> !fieldValues.getOrDefault(FIELD_TEXT, "").isEmpty())
            .map(
                fieldValues ->
                    new TextBefore(
                        fieldValues.getOrDefault(FIELD_TEXT, ""),
                        Boolean.parseBoolean(fieldValues.getOrDefault(FIELD_AUTOMATIC, ""))))
            .toList(),
        configuration
            .getTemplateDefinitions(
                PARAMETER_TEMPLATES,
                List.of(
                    TemplateReplacement.FIELD_REPLACEMENT,
                    TemplateReplacement.FIELD_AUTOMATIC,
                    TemplateReplacement.FIELD_EXTRACTION,
                    TemplateReplacement.FIELD_FULL_REPLACEMENT))
            .stream()
            .map(TemplateReplacement::of)
            .toList(),
        findTemplateParameters(configuration),
        configuration.getStrings(PARAMETER_LINKS_FIRST),
        configuration.getStrings(PARAMETER_LINKS_LAST),
        findLinksFull(configuration));
  }

  private static Optional<Pattern> compile(final String expression) {
    try {
      return Optional.of(Pattern.compile(expression));
    } catch (final PatternSyntaxException _) {
      return Optional.empty();
    }
  }

  private static Map<String, List<TemplateTextParameter>> findTemplateParameters(
      final CheckAlgorithmConfiguration configuration) {
    final Map<String, List<TemplateTextParameter>> parameters = new HashMap<>();
    for (final TemplateDefinition definition :
        configuration.getTemplateDefinitions(
            PARAMETER_TEMPLATE_PARAMS, List.of(FIELD_PARAM, FIELD_AUTOMATIC))) {
      definition
          .parameter(FIELD_PARAM)
          .ifPresent(
              parameter ->
                  parameters
                      .computeIfAbsent(definition.template(), _ -> new ArrayList<>())
                      .add(
                          new TemplateTextParameter(
                              parameter,
                              definition
                                  .parameter(FIELD_AUTOMATIC)
                                  .map(Boolean::parseBoolean)
                                  .orElse(false))));
    }
    return parameters.entrySet().stream()
        .collect(
            Collectors.toUnmodifiableMap(
                Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
  }

  private static Map<String, Set<String>> findLinksFull(
      final CheckAlgorithmConfiguration configuration) {
    final Map<String, Set<String>> links = new HashMap<>();
    for (final Map<String, String> fieldValues :
        configuration.getFieldValues(PARAMETER_LINKS_FULL, List.of(FIELD_LINK, FIELD_URL))) {
      final String link = fieldValues.getOrDefault(FIELD_LINK, "");
      if (!link.isEmpty()) {
        final Set<String> urls = links.computeIfAbsent(link, _ -> new HashSet<>());
        Optional.ofNullable(fieldValues.get(FIELD_URL))
            .filter(url -> !url.isEmpty())
            .ifPresent(urls::add);
      }
    }
    return links.entrySet().stream()
        .collect(
            Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
  }
}
