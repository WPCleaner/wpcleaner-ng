package org.wpcleaner.api.api.query;

/*
 * SPDX-FileCopyrightText: © 2025 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public enum QueryParameters {
  CONTINUE("continue"),
  CONVERT_TITLES("converttitles"),
  EXPORT("export"),
  EXPORT_NO_WRAP("exportnowrap"),
  EXPORT_SCHEMA("exportschema"),
  GENERATOR("generator"),
  INDEX_PAGE_IDS("indexpageids"),
  INTERWIKI_URL("iwurl"),
  LIST("list"),
  META("meta"),
  PAGE_IDS("pageids"),
  PROPERTIES("prop"),
  RAW_CONTINUE("rawcontinue"),
  REDIRECTS("redirects"),
  REVISION_IDS("revids"),
  TITLES("titles");

  public final String value;

  QueryParameters(final String value) {
    this.value = value;
  }

  public enum List {
    ABUSE_LOG("abuselog"),
    CATEGORY_MEMBERS("categorymembers"),
    EMBEDDED_IN("embeddedin"),
    LINT_ERRORS("linterrors"),
    RANDOM("random"),
    RECENT_CHANGES("recentchanges"),
    SEARCH("search"),
    TAGS("tags"),
    USERS("users");

    public final String value;

    List(final String value) {
      this.value = value;
    }
  }

  public enum Meta {
    ALL_MESSAGES("allmessages"),
    SITE_INFO("siteinfo"),
    TOKENS("tokens");

    public final String value;

    Meta(final String value) {
      this.value = value;
    }
  }

  public enum Properties {
    INFO("info"),
    LANGLINKS("langlinks"),
    LINKS("links"),
    LINKS_HERE("linkshere"),
    REVISIONS("revisions"),
    TEMPLATES("templates");

    public final String value;

    Properties(final String value) {
      this.value = value;
    }
  }
}
