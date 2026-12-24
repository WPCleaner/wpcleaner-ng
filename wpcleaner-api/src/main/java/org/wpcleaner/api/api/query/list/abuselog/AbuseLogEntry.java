package org.wpcleaner.api.api.query.list.abuselog;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import java.time.Instant;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public record AbuseLogEntry(
    @JsonProperty("action") @Nullable String action,
    @JsonProperty("details") @JsonSetter(nulls = Nulls.AS_EMPTY)
        Map<String, @Nullable Object> details,
    @JsonProperty("filter") @Nullable String filter,
    @JsonProperty("filter_id") @Nullable String filterId,
    @JsonProperty("hidden") @Nullable Boolean hidden,
    @JsonProperty("id") @Nullable Long id,
    @JsonProperty("ns") int namespace,
    @JsonProperty("result") @Nullable String result,
    @JsonProperty("revid") @Nullable Long revisionId,
    @JsonProperty("timestamp") @Nullable Instant timestamp,
    @JsonProperty("title") @Nullable String title,
    @JsonProperty("user") @Nullable String user) {}
