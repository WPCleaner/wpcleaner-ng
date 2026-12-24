package org.wpcleaner.api.api.query.list.abuselog;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.wpcleaner.api.SpringBootTestConfig;
import org.wpcleaner.api.api.ApiException;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

@SpringBootTest(classes = SpringBootTestConfig.class)
class ApiAbuseLogTest {

  @Autowired private ApiAbuseLog apiAbuseLog;

  @DisplayName("Retrieve the last entries of the abuse log")
  @Test
  void retrieveAbuseLog() {
    final List<AbuseLogEntry> entries =
        apiAbuseLog.retrieveAbuseLog(
            WikipediaDefinitions.FR,
            AbuseLogQuery.emptyBuilder()
                .properties(
                    Set.of(
                        AbuseLogParameters.Properties.ACTION,
                        AbuseLogParameters.Properties.FILTER,
                        AbuseLogParameters.Properties.HIDDEN,
                        AbuseLogParameters.Properties.IDS,
                        AbuseLogParameters.Properties.RESULT,
                        AbuseLogParameters.Properties.REVISION_ID,
                        AbuseLogParameters.Properties.TIMESTAMP,
                        AbuseLogParameters.Properties.TITLE,
                        AbuseLogParameters.Properties.USER))
                .limit(Limit.of(5))
                .build());

    Assertions.assertThat(entries)
        .isNotEmpty()
        .hasSizeLessThanOrEqualTo(5)
        .allSatisfy(
            entry -> {
              Assertions.assertThat(entry.id()).isPositive();
              Assertions.assertThat(entry.title()).isNotBlank();
              Assertions.assertThat(entry.timestamp()).isNotNull();
              Assertions.assertThat(entry.filter()).isNotNull();
            });
  }

  @DisplayName("Retrieving the abuse log of a filter anonymously is refused on French Wikipedia")
  @Test
  void retrieveAbuseLogOfFilterAnonymously() {
    final AbuseLogQuery query = AbuseLogQuery.emptyBuilder().filter(Set.of("241")).build();

    Assertions.assertThatThrownBy(
            () -> apiAbuseLog.retrieveAbuseLog(WikipediaDefinitions.FR, query))
        .isInstanceOf(ApiException.class);
  }
}
