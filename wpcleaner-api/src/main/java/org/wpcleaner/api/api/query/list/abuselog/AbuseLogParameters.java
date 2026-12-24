package org.wpcleaner.api.api.query.list.abuselog;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public enum AbuseLogParameters {
  CONTINUE("aflcontinue"),
  DIRECTION("afldir"),
  END("aflend"),
  FILTER("aflfilter"),
  LIMIT("afllimit"),
  LOG_ID("afllogid"),
  PROPERTIES("aflprop"),
  START("aflstart"),
  TITLE("afltitle"),
  USER("afluser"),
  ;

  public final String value;

  AbuseLogParameters(final String value) {
    this.value = value;
  }

  public enum Direction {
    NEWER("newer"),
    OLDER("older");

    public final String value;

    Direction(final String value) {
      this.value = value;
    }
  }

  public enum Properties {
    ACTION("action"),
    DETAILS("details"),
    FILTER("filter"),
    HIDDEN("hidden"),
    IDS("ids"),
    RESULT("result"),
    REVISION_ID("revid"),
    TIMESTAMP("timestamp"),
    TITLE("title"),
    USER("user");

    public final String value;

    Properties(final String value) {
      this.value = value;
    }
  }
}
