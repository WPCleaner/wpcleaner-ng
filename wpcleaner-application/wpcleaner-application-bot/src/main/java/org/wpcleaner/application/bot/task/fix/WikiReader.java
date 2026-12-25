package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.lang.invoke.MethodHandles;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;
import org.wpcleaner.api.api.ApiException;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.Slot;
import org.wpcleaner.api.api.query.list.abuselog.AbuseLogEntry;
import org.wpcleaner.api.api.query.list.abuselog.ApiAbuseLog;
import org.wpcleaner.api.api.query.list.categorymembers.ApiCategoryMembers;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMember;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMembersParameters;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMembersQuery;
import org.wpcleaner.api.api.query.list.linterrors.ApiLintErrors;
import org.wpcleaner.api.api.query.list.linterrors.LintErrorsQuery;
import org.wpcleaner.api.api.query.list.linterrors.PageLintError;
import org.wpcleaner.api.api.query.prop.revisions.ApiRevisions;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.RevisionsParameters;
import org.wpcleaner.api.api.query.prop.revisions.RevisionsQuery;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.request.RequestLimits;
import org.wpcleaner.application.bot.request.RequestThrottle;

public final class WikiReader {

  public static final RevisionsQuery CONTENT_QUERY =
      RevisionsQuery.emptyBuilder()
          .properties(
              Set.of(
                  RevisionsParameters.Properties.CONTENT,
                  RevisionsParameters.Properties.CONTENT_MODEL,
                  RevisionsParameters.Properties.IDS,
                  RevisionsParameters.Properties.TIMESTAMP))
          .slots(Set.of(Slot.MAIN))
          .build();
  public static final int MAX_ENCODED_TITLES_LENGTH = 4000;

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
  private static final int MAX_ATTEMPTS = 3;
  private static final String ENCODED_TITLES_SEPARATOR = "%7C";

  private final WikiDefinition wiki;
  private final ApiAbuseLog apiAbuseLog;
  private final ApiRevisions apiRevisions;
  private final ApiCategoryMembers apiCategoryMembers;
  private final ApiLintErrors apiLintErrors;
  private final RequestThrottle throttle;
  private final int maxTitles;

  public WikiReader(
      final WikiDefinition wiki,
      final ApiAbuseLog apiAbuseLog,
      final ApiRevisions apiRevisions,
      final ApiCategoryMembers apiCategoryMembers,
      final ApiLintErrors apiLintErrors,
      final RequestLimits limits) {
    this.wiki = wiki;
    this.apiAbuseLog = apiAbuseLog;
    this.apiRevisions = apiRevisions;
    this.apiCategoryMembers = apiCategoryMembers;
    this.apiLintErrors = apiLintErrors;
    this.throttle = new RequestThrottle(limits.interval());
    this.maxTitles = limits.maxPageIds();
  }

  public List<Page> retrieveContents(final List<String> titles) throws InterruptedException {
    final List<Page> pages = new ArrayList<>();
    for (final List<String> batch : splitTitles(titles)) {
      pages.addAll(
          retrieve(
              "the contents of %d pages".formatted(batch.size()),
              () -> apiRevisions.retrieveRevisionsByTitle(wiki, batch, CONTENT_QUERY)));
    }
    return List.copyOf(pages);
  }

  private List<List<String>> splitTitles(final List<String> titles) {
    final List<List<String>> batches = new ArrayList<>();
    final List<String> batch = new ArrayList<>();
    int batchLength = 0;
    for (final String title : titles) {
      final int titleLength = encodedLength(title);
      if (!batch.isEmpty()
          && (batch.size() >= maxTitles || batchLength + titleLength > MAX_ENCODED_TITLES_LENGTH)) {
        batches.add(List.copyOf(batch));
        batch.clear();
        batchLength = 0;
      }
      batch.add(title);
      batchLength += titleLength;
    }
    if (!batch.isEmpty()) {
      batches.add(List.copyOf(batch));
    }
    return List.copyOf(batches);
  }

  private static int encodedLength(final String title) {
    return URLEncoder.encode(title, StandardCharsets.UTF_8).length()
        + ENCODED_TITLES_SEPARATOR.length();
  }

  public List<CategoryMember> retrieveMembers(
      final String category, final boolean withSubcategories) throws InterruptedException {
    final Set<CategoryMembersParameters.Type> types =
        withSubcategories
            ? Set.of(
                CategoryMembersParameters.Type.FILE,
                CategoryMembersParameters.Type.PAGE,
                CategoryMembersParameters.Type.SUBCATEGORY)
            : Set.of(CategoryMembersParameters.Type.FILE, CategoryMembersParameters.Type.PAGE);
    final CategoryMembersQuery query =
        CategoryMembersQuery.emptyBuilder().limit(Limit.max()).type(types).build();
    return retrieve(
        "the members of %s".formatted(category),
        () -> apiCategoryMembers.retrieveCategoryMembersByTitle(wiki, category, query));
  }

  public static LintErrorsQuery lintErrorsQuery(final String category) {
    return LintErrorsQuery.emptyBuilder().categories(Set.of(category)).limit(Limit.max()).build();
  }

  public List<PageLintError> retrieveLintErrors(
      final String category, @Nullable final Integer maxErrors) throws InterruptedException {
    return retrieve(
        "the lint errors of %s".formatted(category),
        () -> apiLintErrors.retrieveLintErrors(wiki, lintErrorsQuery(category), maxErrors));
  }

  public List<AbuseLogEntry> retrieveAbuseLog(final int abuseFilter, final int maxEntries)
      throws InterruptedException {
    return retrieve(
        "the log of abuse filter %d".formatted(abuseFilter),
        () -> apiAbuseLog.retrieveAbuseLog(wiki, AbuseLogs.filterQuery(abuseFilter), maxEntries));
  }

  private <T> List<T> retrieve(final String description, final Retrieval<T> retrieval)
      throws InterruptedException {
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      throttle.await();
      try {
        return retrieval.retrieve();
      } catch (final RestClientException | ApiException e) {
        LOGGER.warn("Attempt {} to retrieve {} failed: {}", attempt, description, e.getMessage());
      }
    }
    LOGGER.error("Unable to retrieve {}", description);
    return List.of();
  }

  @FunctionalInterface
  private interface Retrieval<T> {

    List<T> retrieve();
  }
}
