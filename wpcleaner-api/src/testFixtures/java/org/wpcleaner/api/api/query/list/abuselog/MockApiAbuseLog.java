package org.wpcleaner.api.api.query.list.abuselog;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.api.ApiAnswer;
import org.wpcleaner.api.api.ApiError;
import org.wpcleaner.api.api.ApiParameters;
import org.wpcleaner.api.api.ApiRequestExpectation;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.QueryParameters;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

public final class MockApiAbuseLog {

  private final MockRestServiceServer mediaWikiServer;

  public MockApiAbuseLog(final MockRestServiceServer mediaWikiServer) {
    this.mediaWikiServer = mediaWikiServer;
  }

  public AbuseLogAnswer givenRetrieveAbuseLog(
      final WikiDefinition wiki, final AbuseLogQuery query) {
    return givenRetrieveAbuseLog(wiki, query, Map.of());
  }

  public AbuseLogAnswer givenRetrieveAbuseLog(
      final WikiDefinition wiki,
      final AbuseLogQuery query,
      final Map<String, String> continuation) {
    final ApiRequestExpectation request =
        ApiRequestExpectation.of(mediaWikiServer, wiki, ApiParameters.Action.QUERY);
    request.queryParam(QueryParameters.LIST.value, QueryParameters.List.ABUSE_LOG.value);
    if (!continuation.containsKey(AbuseLogParameters.CONTINUE.value)) {
      request.queryParam(AbuseLogParameters.CONTINUE.value, query.aflContinue());
    }
    request.queryParam(
        AbuseLogParameters.DIRECTION.value, query.direction(), direction -> direction.value);
    request.queryParam(AbuseLogParameters.END.value, query.end(), Instant::toString);
    request.queryParamCollection(AbuseLogParameters.FILTER.value, query.filter());
    request.queryParam(AbuseLogParameters.LIMIT.value, query.limit(), Limit::value);
    request.queryParam(AbuseLogParameters.LOG_ID.value, query.logId());
    request.queryParamCollection(
        AbuseLogParameters.PROPERTIES.value, query.properties(), property -> property.value);
    request.queryParam(AbuseLogParameters.START.value, query.start(), Instant::toString);
    request.queryParam(AbuseLogParameters.TITLE.value, query.title());
    request.queryParam(AbuseLogParameters.USER.value, query.user());
    continuation.forEach(request::queryParam);
    return new AbuseLogAnswer(request.answer());
  }

  public record AbuseLogAnswer(ApiAnswer answer) {

    public void willReturn(final List<AbuseLogEntry> entries) {
      answer.willReturnQuery("abuselog", createEntries(entries));
    }

    public void willReturn(
        final List<AbuseLogEntry> entries, final Map<String, String> continuation) {
      answer.willReturn(
          Map.of("continue", continuation, "query", Map.of("abuselog", createEntries(entries))));
    }

    public void willReturnErrors(final List<ApiError> errors) {
      answer.willReturnErrors(errors);
    }

    private static List<Map<String, @Nullable Object>> createEntries(
        final List<AbuseLogEntry> entries) {
      return entries.stream().map(AbuseLogAnswer::createEntry).toList();
    }

    private static Map<String, @Nullable Object> createEntry(final AbuseLogEntry entry) {
      final Map<String, @Nullable Object> result = new LinkedHashMap<>();
      result.put("action", entry.action());
      result.put("details", entry.details());
      result.put("filter", entry.filter());
      result.put("filter_id", entry.filterId());
      result.put("hidden", entry.hidden());
      result.put("id", entry.id());
      result.put("ns", entry.namespace());
      result.put("result", entry.result());
      result.put("revid", entry.revisionId());
      result.put("timestamp", Objects.toString(entry.timestamp(), null));
      result.put("title", entry.title());
      result.put("user", entry.user());
      return result;
    }
  }
}
