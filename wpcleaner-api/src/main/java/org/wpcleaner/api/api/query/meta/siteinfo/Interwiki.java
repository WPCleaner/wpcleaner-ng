package org.wpcleaner.api.api.query.meta.siteinfo;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonProperty;
import org.jspecify.annotations.Nullable;

public record Interwiki(
    @JsonProperty("deprecated") @Nullable String deprecated,
    @JsonProperty("language") @Nullable String language,
    @JsonProperty("local") @Nullable Boolean local,
    @JsonProperty("localinterwiki") @Nullable Boolean localInterwiki,
    @JsonProperty("prefix") String prefix,
    @JsonProperty("url") String url) {}
