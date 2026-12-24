package org.wpcleaner.api.api.query.list.abuselog;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.time.Instant;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.api.Limit;

public record AbuseLogQuery(
    @Nullable String aflContinue,
    AbuseLogParameters.@Nullable Direction direction,
    @Nullable Instant end,
    Set<String> filter,
    @Nullable Limit limit,
    @Nullable Long logId,
    Set<AbuseLogParameters.Properties> properties,
    @Nullable Instant start,
    @Nullable String title,
    @Nullable String user) {

  public AbuseLogQuery {
    filter = Set.copyOf(filter);
    properties = Set.copyOf(properties);
  }

  public Builder builder() {
    return emptyBuilder()
        .aflContinue(aflContinue)
        .direction(direction)
        .end(end)
        .filter(filter)
        .limit(limit)
        .logId(logId)
        .properties(properties)
        .start(start)
        .title(title)
        .user(user);
  }

  public static Builder emptyBuilder() {
    return new Builder();
  }

  public static class Builder {

    private @Nullable String aflContinue;
    private AbuseLogParameters.@Nullable Direction direction;
    private @Nullable Instant end;
    private Set<String> filter = Set.of();
    private @Nullable Limit limit;
    private @Nullable Long logId;
    private Set<AbuseLogParameters.Properties> properties = Set.of();
    private @Nullable Instant start;
    private @Nullable String title;
    private @Nullable String user;

    public Builder aflContinue(final @Nullable String aflContinue) {
      this.aflContinue = aflContinue;
      return this;
    }

    public Builder direction(final AbuseLogParameters.@Nullable Direction direction) {
      this.direction = direction;
      return this;
    }

    public Builder end(final @Nullable Instant end) {
      this.end = end;
      return this;
    }

    public Builder filter(final Set<String> filter) {
      this.filter = filter;
      return this;
    }

    public Builder limit(final @Nullable Limit limit) {
      this.limit = limit;
      return this;
    }

    public Builder logId(final @Nullable Long logId) {
      this.logId = logId;
      return this;
    }

    public Builder properties(final Set<AbuseLogParameters.Properties> properties) {
      this.properties = properties;
      return this;
    }

    public Builder start(final @Nullable Instant start) {
      this.start = start;
      return this;
    }

    public Builder title(final @Nullable String title) {
      this.title = title;
      return this;
    }

    public Builder user(final @Nullable String user) {
      this.user = user;
      return this;
    }

    public AbuseLogQuery build() {
      return new AbuseLogQuery(
          aflContinue, direction, end, filter, limit, logId, properties, start, title, user);
    }
  }
}
