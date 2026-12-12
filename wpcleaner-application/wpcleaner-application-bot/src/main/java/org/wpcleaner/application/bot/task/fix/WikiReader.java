package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;
import org.wpcleaner.api.api.ApiException;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.Slot;
import org.wpcleaner.api.api.query.list.categorymembers.ApiCategoryMembers;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMember;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMembersParameters;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMembersQuery;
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

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
  private static final int MAX_ATTEMPTS = 3;

  private final WikiDefinition wiki;
  private final ApiRevisions apiRevisions;
  private final ApiCategoryMembers apiCategoryMembers;
  private final RequestThrottle throttle;

  public WikiReader(
      final WikiDefinition wiki,
      final ApiRevisions apiRevisions,
      final ApiCategoryMembers apiCategoryMembers,
      final RequestLimits limits) {
    this.wiki = wiki;
    this.apiRevisions = apiRevisions;
    this.apiCategoryMembers = apiCategoryMembers;
    this.throttle = new RequestThrottle(limits.interval());
  }

  public List<Page> retrieveContents(final List<String> titles) throws InterruptedException {
    return retrieve(
        "the contents of %d pages".formatted(titles.size()),
        () -> apiRevisions.retrieveRevisionsByTitle(wiki, titles, CONTENT_QUERY));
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
