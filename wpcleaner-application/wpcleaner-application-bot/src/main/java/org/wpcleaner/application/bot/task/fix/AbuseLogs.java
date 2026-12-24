package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.list.abuselog.AbuseLogEntry;
import org.wpcleaner.api.api.query.list.abuselog.AbuseLogParameters;
import org.wpcleaner.api.api.query.list.abuselog.AbuseLogQuery;

final class AbuseLogs {

  private AbuseLogs() {}

  static AbuseLogQuery filterQuery(final int abuseFilter) {
    return AbuseLogQuery.emptyBuilder()
        .filter(Set.of(Integer.toString(abuseFilter)))
        .limit(Limit.max())
        .properties(Set.of(AbuseLogParameters.Properties.TITLE))
        .build();
  }

  static List<SourcePage> reportedPages(final List<AbuseLogEntry> entries) {
    return entries.stream()
        .flatMap(
            entry ->
                Stream.ofNullable(entry.title())
                    .map(title -> new SourcePage(entry.namespace(), title)))
        .distinct()
        .toList();
  }
}
