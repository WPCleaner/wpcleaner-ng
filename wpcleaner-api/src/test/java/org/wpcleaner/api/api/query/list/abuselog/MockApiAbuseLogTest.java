package org.wpcleaner.api.api.query.list.abuselog;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.ApiSpringBootTest;
import org.wpcleaner.api.api.ApiError;
import org.wpcleaner.api.api.ApiException;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

@ApiSpringBootTest
class MockApiAbuseLogTest {

  private static final AbuseLogQuery FILTER_QUERY =
      AbuseLogQuery.emptyBuilder().filter(Set.of("241")).build();
  private static final Map<String, String> FIRST_CONTINUATION =
      Map.of("aflcontinue", "20261101100000|1002", "continue", "-||");
  private static final Map<String, String> SECOND_CONTINUATION =
      Map.of("aflcontinue", "20261101090000|1004", "continue", "-||");

  @Autowired private ApiAbuseLog apiAbuseLog;
  @Autowired private MockApiAbuseLog mockApiAbuseLog;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @AfterEach
  void tearDown() {
    mediaWikiServer.reset();
  }

  @DisplayName("Retrieve the abuse log with every parameter returns the entries given to the mock")
  @Test
  void retrieveAbuseLog() {
    // GIVEN
    final AbuseLogQuery query =
        AbuseLogQuery.emptyBuilder()
            .aflContinue("20261101100000|1002")
            .direction(AbuseLogParameters.Direction.OLDER)
            .end(Instant.parse("2026-10-01T00:00:00Z"))
            .filter(Set.of("241", "3"))
            .limit(Limit.max())
            .logId(1_000L)
            .properties(Set.of(AbuseLogParameters.Properties.values()))
            .start(Instant.parse("2026-11-01T00:00:00Z"))
            .title("Paris")
            .user("Example")
            .build();
    final List<AbuseLogEntry> entries =
        List.of(
            new AbuseLogEntry(
                "edit",
                Map.of("user_name", "Example"),
                "Filter",
                "241",
                false,
                1_000L,
                0,
                "tag",
                2_000L,
                Instant.parse("2026-10-31T10:00:00Z"),
                "Paris",
                "Example"));
    mockApiAbuseLog.givenRetrieveAbuseLog(WikipediaDefinitions.FR, query).willReturn(entries);

    // WHEN
    final List<AbuseLogEntry> result = apiAbuseLog.retrieveAbuseLog(WikipediaDefinitions.FR, query);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(result).isEqualTo(entries);
  }

  @DisplayName("Retrieve the abuse log fails when the API returns errors")
  @Test
  void retrieveAbuseLogWithErrors() {
    // GIVEN
    mockApiAbuseLog
        .givenRetrieveAbuseLog(WikipediaDefinitions.FR, FILTER_QUERY)
        .willReturnErrors(
            List.of(new ApiError("permissiondenied", "abuselog", "Permission denied.")));

    // WHEN, THEN
    Assertions.assertThatThrownBy(
            () -> apiAbuseLog.retrieveAbuseLog(WikipediaDefinitions.FR, FILTER_QUERY))
        .isInstanceOf(ApiException.class);
  }

  @DisplayName("Retrieve the abuse log with a maximum follows the continuation up to the maximum")
  @Test
  void retrieveAbuseLogUpToMaximum() {
    // GIVEN
    mockApiAbuseLog
        .givenRetrieveAbuseLog(WikipediaDefinitions.FR, FILTER_QUERY)
        .willReturn(List.of(createEntry(1_000L), createEntry(1_001L)), FIRST_CONTINUATION);
    mockApiAbuseLog
        .givenRetrieveAbuseLog(WikipediaDefinitions.FR, FILTER_QUERY, FIRST_CONTINUATION)
        .willReturn(List.of(createEntry(1_002L), createEntry(1_003L)), SECOND_CONTINUATION);

    // WHEN
    final List<AbuseLogEntry> result =
        apiAbuseLog.retrieveAbuseLog(WikipediaDefinitions.FR, FILTER_QUERY, 3);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(result)
        .extracting(AbuseLogEntry::id)
        .containsExactly(1_000L, 1_001L, 1_002L);
  }

  private static AbuseLogEntry createEntry(final long id) {
    return new AbuseLogEntry(
        null, Map.of(), null, null, null, id, 0, null, null, null, "Paris", null);
  }
}
