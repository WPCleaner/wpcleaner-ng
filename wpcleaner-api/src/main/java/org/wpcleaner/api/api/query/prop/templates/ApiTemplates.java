package org.wpcleaner.api.api.query.prop.templates;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriBuilder;
import org.wpcleaner.api.api.ApiError;
import org.wpcleaner.api.api.ApiParameters;
import org.wpcleaner.api.api.ApiRestClient;
import org.wpcleaner.api.api.ApiUriBuilder;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.QueryParameters;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class ApiTemplates {

  private final ApiRestClient restClient;

  public ApiTemplates(final ApiRestClient restClient) {
    this.restClient = restClient;
  }

  public List<Template> retrieveTemplatesByPageId(
      final WikiDefinition wiki,
      final List<Integer> pageIds,
      @Nullable final TemplatesQuery options) {
    return retrieveTemplates(wiki, QueryParameters.PAGE_IDS.value, pageIds, options);
  }

  public List<Template> retrieveTemplatesByTitle(
      final WikiDefinition wiki,
      final List<String> titles,
      @Nullable final TemplatesQuery options) {
    return retrieveTemplates(wiki, QueryParameters.TITLES.value, titles, options);
  }

  private <T> List<Template> retrieveTemplates(
      final WikiDefinition wiki,
      final String key,
      final List<T> values,
      @Nullable final TemplatesQuery options) {
    final Map<String, Template> templates = new LinkedHashMap<>();
    Map<String, String> continuation = Map.of();
    do {
      final Map<String, String> requestContinuation = continuation;
      final Response response =
          restClient
              .getRestClient(wiki)
              .get()
              .uri(uriBuilder -> computeUri(uriBuilder, key, values, options, requestContinuation))
              .retrieve()
              .body(Response.class);
      Optional.ofNullable(response)
          .map(Response::query)
          .map(ResponseQuery::pages)
          .orElseGet(List::of)
          .forEach(template -> templates.putIfAbsent(getTemplateKey(template), template));
      continuation = Optional.ofNullable(response).map(Response::continuation).orElseGet(Map::of);
    } while (!continuation.isEmpty());
    return List.copyOf(templates.values());
  }

  private static String getTemplateKey(final Template template) {
    return Objects.requireNonNullElseGet(template.title(), () -> String.valueOf(template.pageId()));
  }

  private <T> URI computeUri(
      final UriBuilder uriBuilder,
      final String key,
      final List<T> values,
      @Nullable final TemplatesQuery options,
      final Map<String, String> continuation) {
    final ApiUriBuilder builder = ApiUriBuilder.of(uriBuilder, ApiParameters.Action.QUERY);
    builder.queryParam(QueryParameters.GENERATOR.value, QueryParameters.Properties.TEMPLATES.value);
    builder.queryParam(QueryParameters.PROPERTIES.value, QueryParameters.Properties.INFO.value);
    builder.queryParamCollection(key, values);
    if (options != null) {
      computeOptions(builder, options);
    }
    continuation.forEach(builder::queryParam);
    return builder.build();
  }

  private void computeOptions(final ApiUriBuilder builder, final TemplatesQuery options) {
    builder.queryParam(
        TemplatesParameters.DIRECTION.value, options.direction(), direction -> direction.value);
    builder.queryParam(TemplatesParameters.LIMIT.value, options.limit(), Limit::value);
    builder.queryParamCollection(
        TemplatesParameters.NAMESPACE.value,
        options.namespace(),
        namespace -> Integer.toString(namespace.id()));
    builder.queryParamCollection(TemplatesParameters.TEMPLATES.value, options.templates());
  }

  private record Response(
      @JsonProperty("batchcomplete") @Nullable Boolean batchComplete,
      @JsonProperty("continue") @Nullable Map<String, String> continuation,
      @JsonProperty("query") @Nullable ResponseQuery query) {}

  private record ResponseQuery(
      @JsonProperty("docref") @Nullable String docref,
      @JsonProperty("errors") @JsonSetter(nulls = Nulls.AS_EMPTY) List<ApiError> errors,
      @JsonProperty("pages") @JsonSetter(nulls = Nulls.AS_EMPTY) List<Template> pages,
      @JsonProperty("warnings") @JsonSetter(nulls = Nulls.AS_EMPTY) List<ApiError> warnings) {}
}
