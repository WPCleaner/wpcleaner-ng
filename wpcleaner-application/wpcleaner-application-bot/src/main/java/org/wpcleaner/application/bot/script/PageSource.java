package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
  @JsonSubTypes.Type(value = LocalFilesSource.class, name = LocalFilesSource.TYPE),
  @JsonSubTypes.Type(value = CheckWikiSource.class, name = CheckWikiSource.TYPE),
  @JsonSubTypes.Type(value = WikiPagesSource.class, name = WikiPagesSource.TYPE),
  @JsonSubTypes.Type(value = CategoryMembersSource.class, name = CategoryMembersSource.TYPE),
  @JsonSubTypes.Type(value = LintSource.class, name = LintSource.TYPE),
  @JsonSubTypes.Type(value = AbuseFilterSource.class, name = AbuseFilterSource.TYPE)
})
public sealed interface PageSource
    permits LocalFilesSource,
        CheckWikiSource,
        WikiPagesSource,
        CategoryMembersSource,
        LintSource,
        AbuseFilterSource {}
