package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.test.context.TestComponent;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.Slot;
import org.wpcleaner.api.api.query.list.abuselog.AbuseLogEntry;
import org.wpcleaner.api.api.query.list.abuselog.MockApiAbuseLog;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMember;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMembersParameters;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMembersQuery;
import org.wpcleaner.api.api.query.list.categorymembers.MockApiCategoryMembers;
import org.wpcleaner.api.api.query.list.linterrors.MockApiLintErrors;
import org.wpcleaner.api.api.query.list.linterrors.PageLintError;
import org.wpcleaner.api.api.query.prop.revisions.MockApiRevisions;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.Revision;
import org.wpcleaner.api.api.query.prop.revisions.RevisionSlot;
import org.wpcleaner.application.bot.BotCredentialsReader;
import org.wpcleaner.application.bot.content.ContentPage;

@TestComponent
public final class MockWikiContents {

  public static final Instant TIMESTAMP = Instant.parse("2026-11-01T10:00:00Z");

  private final MockApiAbuseLog mockApiAbuseLog;
  private final MockApiCategoryMembers mockApiCategoryMembers;
  private final MockApiLintErrors mockApiLintErrors;
  private final MockApiRevisions mockApiRevisions;

  public MockWikiContents(
      final MockApiAbuseLog mockApiAbuseLog,
      final MockApiCategoryMembers mockApiCategoryMembers,
      final MockApiLintErrors mockApiLintErrors,
      final MockApiRevisions mockApiRevisions) {
    this.mockApiAbuseLog = mockApiAbuseLog;
    this.mockApiCategoryMembers = mockApiCategoryMembers;
    this.mockApiLintErrors = mockApiLintErrors;
    this.mockApiRevisions = mockApiRevisions;
  }

  public void givenLintErrors(final String category, final List<PageLintError> errors) {
    givenLintErrors(category, Map.of(), errors, Map.of());
  }

  public void givenLintErrors(
      final String category,
      final Map<String, String> continuation,
      final List<PageLintError> errors,
      final Map<String, String> nextContinuation) {
    mockApiLintErrors
        .givenRetrieveLintErrors(
            BotCredentialsReader.WIKI, WikiReader.lintErrorsQuery(category), continuation)
        .willReturn(errors, nextContinuation);
  }

  public static PageLintError createLintError(
      final String category, final long lintId, final int namespace, final String title) {
    return new PageLintError(category, lintId, List.of(), namespace, lintId, Map.of(), null, title);
  }

  public void givenAbuseLog(final int abuseFilter, final List<AbuseLogEntry> entries) {
    mockApiAbuseLog
        .givenRetrieveAbuseLog(BotCredentialsReader.WIKI, AbuseLogs.filterQuery(abuseFilter))
        .willReturn(entries);
  }

  public static AbuseLogEntry createAbuseLogEntry(final int namespace, final String title) {
    return new AbuseLogEntry(
        null, Map.of(), null, null, null, null, namespace, null, null, null, title, null);
  }

  public void givenContents(final List<String> titles, final List<Page> pages) {
    mockApiRevisions
        .givenRetrieveRevisionsByTitle(BotCredentialsReader.WIKI, titles, WikiReader.CONTENT_QUERY)
        .willReturn(pages);
  }

  public void givenMembers(
      final String category, final boolean withSubcategories, final List<CategoryMember> members) {
    final Set<CategoryMembersParameters.Type> types =
        withSubcategories
            ? Set.of(
                CategoryMembersParameters.Type.FILE,
                CategoryMembersParameters.Type.PAGE,
                CategoryMembersParameters.Type.SUBCATEGORY)
            : Set.of(CategoryMembersParameters.Type.FILE, CategoryMembersParameters.Type.PAGE);
    mockApiCategoryMembers
        .givenRetrieveCategoryMembersByTitle(
            BotCredentialsReader.WIKI,
            category,
            CategoryMembersQuery.emptyBuilder().limit(Limit.max()).type(types).build())
        .willReturn(members);
  }

  public static CategoryMember createMember(final int namespace, final String title) {
    return new CategoryMember(namespace, null, null, null, null, title, null);
  }

  public static List<Page> createPages(final List<String> titles) {
    return titles.stream().map(title -> createPage(0, title, "Une ville.")).toList();
  }

  public static Page createPage(final int namespace, final String title, final String content) {
    final Revision revision =
        new Revision(
            null,
            false,
            null,
            null,
            1,
            null,
            null,
            Map.of(
                Slot.MAIN.value, new RevisionSlot(content, ContentPage.WIKITEXT_MODEL, null, null)),
            List.of(),
            TIMESTAMP,
            null,
            null);
    return new Page(false, namespace, 1, List.of(revision), title);
  }
}
