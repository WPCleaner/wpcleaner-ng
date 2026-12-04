package org.wpcleaner.lib.check.algorithm.link;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.LanguageLinkCheck;
import org.wpcleaner.lib.check.TextInput;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;

public record LanguageLinkTemplate(
    String template,
    String localTitleParameter,
    String languageParameter,
    @Nullable String defaultLanguage,
    String distantTitleParameter,
    String textParameter,
    List<String> order) {

  private static final int LANGUAGE_LINK_ALGORITHM = 68;
  private static final String PARAMETER_TEMPLATE = "template";
  private static final String FIELD_TEMPLATE = "template";
  private static final String FIELD_LOCAL_TITLE = "local_title";
  private static final String FIELD_LANGUAGE = "language";
  private static final String FIELD_DISTANT_TITLE = "distant_title";
  private static final String FIELD_TEXT = "text";
  private static final String FIELD_ORDER = "order";
  private static final List<String> REQUIRED_FIELDS =
      List.of(FIELD_TEMPLATE, FIELD_LOCAL_TITLE, FIELD_LANGUAGE, FIELD_DISTANT_TITLE, FIELD_TEXT);
  private static final List<String> FIELDS =
      Stream.concat(REQUIRED_FIELDS.stream(), Stream.of(FIELD_ORDER)).toList();
  private static final String DEFAULT_LANGUAGE_SEPARATOR = "=";
  private static final String ORDER_SEPARATOR = ",";
  private static final String UNAUTHORIZED_CHARACTERS = "[]{}|<>#\"";
  private static final String ITALIC = "''";

  public LanguageLinkTemplate {
    order = List.copyOf(order);
  }

  public static List<LanguageLinkTemplate> of(final CheckWikiConfiguration configuration) {
    return configuration
        .getAlgorithm(LANGUAGE_LINK_ALGORITHM)
        .map(LanguageLinkTemplate::of)
        .orElseGet(List::of);
  }

  private static List<LanguageLinkTemplate> of(final CheckAlgorithmConfiguration configuration) {
    return configuration.getFieldLists(PARAMETER_TEMPLATE, FIELDS).stream()
        .filter(fieldLists -> fieldLists.keySet().containsAll(REQUIRED_FIELDS))
        .map(LanguageLinkTemplate::of)
        .toList();
  }

  private static LanguageLinkTemplate of(final Map<String, List<String>> fieldLists) {
    final String language = getFirst(fieldLists, FIELD_LANGUAGE);
    final int separator = language.indexOf(DEFAULT_LANGUAGE_SEPARATOR);
    return new LanguageLinkTemplate(
        getFirst(fieldLists, FIELD_TEMPLATE),
        getFirst(fieldLists, FIELD_LOCAL_TITLE),
        separator > 0 ? language.substring(0, separator) : language,
        separator > 0 ? language.substring(separator + 1) : null,
        getFirst(fieldLists, FIELD_DISTANT_TITLE),
        getFirst(fieldLists, FIELD_TEXT),
        fieldLists.getOrDefault(FIELD_ORDER, List.of()).stream()
            .flatMap(parameters -> Arrays.stream(parameters.split(ORDER_SEPARATOR)))
            .map(String::trim)
            .filter(parameter -> !parameter.isEmpty())
            .toList());
  }

  private static String getFirst(final Map<String, List<String>> fieldLists, final String field) {
    return fieldLists.getOrDefault(field, List.of("")).getFirst();
  }

  public static Optional<LanguageLinkCheck> toLanguageLinkCheck(
      final Interwiki interwiki, final String title, final String text) {
    if (interwiki.language() == null) {
      return Optional.empty();
    }
    return ArticleUrl.findHost(interwiki)
        .map(
            host ->
                new LanguageLinkCheck(
                    GT._T("Check language links"),
                    host,
                    title,
                    title,
                    Stream.of(text, title).distinct().toList()));
  }

  public TextInput toTextInput(
      final Interwiki interwiki, final String distantTitle, final String text) {
    final String language =
        interwiki.deprecated() != null ? interwiki.deprecated() : interwiki.prefix();
    final List<String> parameters =
        Stream.concat(
                order.stream(),
                Stream.of(
                    localTitleParameter, languageParameter, distantTitleParameter, textParameter))
            .distinct()
            .filter(
                parameter ->
                    !parameter.equals(languageParameter)
                        || !Objects.equals(language, defaultLanguage))
            .toList();
    return new TextInput(
        GT._T("Replace using template %s", TemplateBuilder.from(template).build()),
        GT._T("What is the title of the page on this wiki?"),
        localTitle ->
            build(parameters, new ParameterValues(localTitle, language, distantTitle, text)),
        UNAUTHORIZED_CHARACTERS,
        text.contains(ITALIC) ? "" : text.trim());
  }

  private String build(final List<String> parameters, final ParameterValues values) {
    return new TemplateBuilder(
            template,
            parameters.stream()
                .map(
                    parameter -> new TemplateBuilder.Parameter(parameter, value(parameter, values)))
                .toList())
        .build();
  }

  private String value(final String parameter, final ParameterValues values) {
    if (parameter.equals(localTitleParameter)) {
      return values.localTitle();
    }
    if (parameter.equals(languageParameter)) {
      return values.language();
    }
    if (parameter.equals(distantTitleParameter)) {
      return values.distantTitle();
    }
    if (parameter.equals(textParameter)) {
      return values.text();
    }
    return "";
  }

  private record ParameterValues(
      String localTitle, String language, String distantTitle, String text) {}
}
