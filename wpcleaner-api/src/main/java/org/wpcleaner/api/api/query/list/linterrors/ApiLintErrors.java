package org.wpcleaner.api.api.query.list.linterrors;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriBuilder;
import org.wpcleaner.api.api.ApiError;
import org.wpcleaner.api.api.ApiParameters;
import org.wpcleaner.api.api.ApiResponse;
import org.wpcleaner.api.api.ApiRestClient;
import org.wpcleaner.api.api.ApiUriBuilder;
import org.wpcleaner.api.api.ApiUtils;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.QueryParameters;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class ApiLintErrors {

  private final ApiRestClient restClient;

  public ApiLintErrors(final ApiRestClient restClient) {
    this.restClient = restClient;
  }

  public List<PageLintError> retrieveLintErrors(
      final WikiDefinition wiki, final LintErrorsQuery query) {
    return retrieveLintErrors(wiki, query, null);
  }

  public List<PageLintError> retrieveLintErrors(
      final WikiDefinition wiki, final LintErrorsQuery query, @Nullable final Integer maxErrors) {
    final List<PageLintError> lintErrors = new ArrayList<>();
    Map<String, String> continuation = Map.of();
    do {
      final Response response =
          ApiUtils.processApiResponse(
              internalRetrieveLintErrors(wiki, query, continuation), Function.identity());
      lintErrors.addAll(
          Optional.ofNullable(response.query()).map(ResponseQuery::lintErrors).orElse(List.of()));
      continuation =
          Optional.ofNullable(response.continuation())
              .filter(_ -> maxErrors != null && lintErrors.size() < maxErrors)
              .orElseGet(Map::of);
    } while (!continuation.isEmpty());
    return maxErrors == null || lintErrors.size() <= maxErrors
        ? List.copyOf(lintErrors)
        : List.copyOf(lintErrors.subList(0, maxErrors));
  }

  @Nullable
  private Response internalRetrieveLintErrors(
      final WikiDefinition wiki,
      final LintErrorsQuery query,
      final Map<String, String> continuation) {
    return restClient
        .getRestClient(wiki)
        .get()
        .uri(uriBuilder -> computeUri(uriBuilder, query, continuation))
        .retrieve()
        .body(Response.class);
  }

  private static URI computeUri(
      final UriBuilder uriBuilder,
      final LintErrorsQuery query,
      final Map<String, String> continuation) {
    final ApiUriBuilder builder = ApiUriBuilder.of(uriBuilder, ApiParameters.Action.QUERY);
    builder.queryParam(QueryParameters.LIST.value, QueryParameters.List.LINT_ERRORS.value);
    builder.queryParamCollection(LintErrorsParameters.CATEGORIES.value, query.categories());
    if (!continuation.containsKey(LintErrorsParameters.FROM.value)) {
      builder.queryParam(LintErrorsParameters.FROM.value, query.from());
    }
    builder.queryParam(LintErrorsParameters.LIMIT.value, query.limit(), Limit::value);
    builder.queryParamCollection(
        LintErrorsParameters.NAMESPACE.value,
        query.namespace(),
        namespace -> Integer.toString(namespace.id()));
    builder.queryParamCollection(LintErrorsParameters.PAGE_ID.value, query.pageId());
    builder.queryParam(LintErrorsParameters.TITLE.value, query.title());
    continuation.forEach(builder::queryParam);
    return builder.build();
  }

  private record Response(
      @JsonProperty("batchcomplete") @Nullable Boolean batchComplete,
      @JsonProperty("continue") @Nullable Map<String, String> continuation,
      @JsonProperty("docref") @Nullable String docRef,
      @JsonProperty("errors") @JsonSetter(nulls = Nulls.AS_EMPTY) List<ApiError> errors,
      @JsonProperty("query") @Nullable ResponseQuery query,
      @JsonProperty("warnings") @JsonSetter(nulls = Nulls.AS_EMPTY) List<ApiError> warnings)
      implements ApiResponse {}

  private record ResponseQuery(
      @JsonProperty("linterrors") @JsonSetter(nulls = Nulls.AS_EMPTY)
          List<PageLintError> lintErrors) {}
}
