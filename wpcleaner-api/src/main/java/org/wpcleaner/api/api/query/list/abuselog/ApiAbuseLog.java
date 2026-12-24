package org.wpcleaner.api.api.query.list.abuselog;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import java.net.URI;
import java.time.Instant;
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
public class ApiAbuseLog {

  private final ApiRestClient restClient;

  public ApiAbuseLog(final ApiRestClient restClient) {
    this.restClient = restClient;
  }

  public List<AbuseLogEntry> retrieveAbuseLog(
      final WikiDefinition wiki, final AbuseLogQuery query) {
    return retrieveAbuseLog(wiki, query, null);
  }

  public List<AbuseLogEntry> retrieveAbuseLog(
      final WikiDefinition wiki, final AbuseLogQuery query, @Nullable final Integer maxEntries) {
    final List<AbuseLogEntry> entries = new ArrayList<>();
    Map<String, String> continuation = Map.of();
    do {
      final Response response =
          ApiUtils.processApiResponse(
              internalRetrieveAbuseLog(wiki, query, continuation), Function.identity());
      entries.addAll(
          Optional.ofNullable(response.query()).map(ResponseQuery::abuseLog).orElse(List.of()));
      continuation =
          Optional.ofNullable(response.continuation())
              .filter(_ -> maxEntries != null && entries.size() < maxEntries)
              .orElseGet(Map::of);
    } while (!continuation.isEmpty());
    return maxEntries == null || entries.size() <= maxEntries
        ? List.copyOf(entries)
        : List.copyOf(entries.subList(0, maxEntries));
  }

  @Nullable
  private Response internalRetrieveAbuseLog(
      final WikiDefinition wiki,
      final AbuseLogQuery query,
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
      final AbuseLogQuery query,
      final Map<String, String> continuation) {
    final ApiUriBuilder builder = ApiUriBuilder.of(uriBuilder, ApiParameters.Action.QUERY);
    builder.queryParam(QueryParameters.LIST.value, QueryParameters.List.ABUSE_LOG.value);
    if (!continuation.containsKey(AbuseLogParameters.CONTINUE.value)) {
      builder.queryParam(AbuseLogParameters.CONTINUE.value, query.aflContinue());
    }
    builder.queryParam(
        AbuseLogParameters.DIRECTION.value, query.direction(), direction -> direction.value);
    builder.queryParam(AbuseLogParameters.END.value, query.end(), Instant::toString);
    builder.queryParamCollection(AbuseLogParameters.FILTER.value, query.filter());
    builder.queryParam(AbuseLogParameters.LIMIT.value, query.limit(), Limit::value);
    builder.queryParam(AbuseLogParameters.LOG_ID.value, query.logId());
    builder.queryParamCollection(
        AbuseLogParameters.PROPERTIES.value, query.properties(), property -> property.value);
    builder.queryParam(AbuseLogParameters.START.value, query.start(), Instant::toString);
    builder.queryParam(AbuseLogParameters.TITLE.value, query.title());
    builder.queryParam(AbuseLogParameters.USER.value, query.user());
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
      @JsonProperty("abuselog") @JsonSetter(nulls = Nulls.AS_EMPTY) List<AbuseLogEntry> abuseLog) {}
}
