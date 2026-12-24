package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;
import org.wpcleaner.api.api.ApiException;
import org.wpcleaner.api.api.query.Slot;
import org.wpcleaner.api.api.query.prop.revisions.ApiRevisions;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.Revision;
import org.wpcleaner.api.api.query.prop.revisions.RevisionSlot;
import org.wpcleaner.api.api.query.prop.revisions.RevisionsParameters;
import org.wpcleaner.api.api.query.prop.revisions.RevisionsQuery;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.content.ContentPage;
import org.wpcleaner.application.bot.request.RequestLimits;
import org.wpcleaner.application.bot.request.RequestThrottle;

public final class CurrentPagesRetriever {

  public static final RevisionsQuery CURRENT_REVISION_QUERY =
      RevisionsQuery.emptyBuilder().properties(Set.of(RevisionsParameters.Properties.IDS)).build();

  public static final RevisionsQuery CURRENT_CONTENT_QUERY =
      RevisionsQuery.emptyBuilder()
          .properties(
              Set.of(
                  RevisionsParameters.Properties.CONTENT,
                  RevisionsParameters.Properties.CONTENT_MODEL))
          .slots(Set.of(Slot.MAIN))
          .build();

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
  private static final int MAX_ATTEMPTS = 3;

  private final WikiDefinition wiki;
  private final ApiRevisions apiRevisions;
  private final RequestThrottle throttle;

  public CurrentPagesRetriever(
      final WikiDefinition wiki, final ApiRevisions apiRevisions, final RequestLimits limits) {
    this.wiki = wiki;
    this.apiRevisions = apiRevisions;
    this.throttle = new RequestThrottle(limits.interval());
  }

  public List<Page> retrieveCurrentRevisions(final List<Integer> pageIds)
      throws InterruptedException {
    return retrieveCurrentPages(pageIds, CURRENT_REVISION_QUERY);
  }

  public List<ContentPage> retrieveCurrentContents(final List<Integer> pageIds)
      throws InterruptedException {
    return retrieveCurrentPages(pageIds, CURRENT_CONTENT_QUERY).stream()
        .map(CurrentPagesRetriever::toContentPage)
        .flatMap(Optional::stream)
        .toList();
  }

  private List<Page> retrieveCurrentPages(final List<Integer> pageIds, final RevisionsQuery query)
      throws InterruptedException {
    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
      throttle.await();
      try {
        return apiRevisions.retrieveRevisionsByPageId(wiki, pageIds, query);
      } catch (final RestClientException | ApiException e) {
        LOGGER.warn(
            "Attempt {} to retrieve the current revisions of {} pages failed: {}",
            attempt,
            pageIds.size(),
            e.getMessage());
      }
    }
    LOGGER.error("Unable to retrieve the current revisions of pages {}", pageIds);
    return List.of();
  }

  private static Optional<ContentPage> toContentPage(final Page page) {
    final Integer pageId = page.pageId();
    final Integer namespace = page.ns();
    final String title = page.title();
    if (page.missing() || pageId == null || namespace == null || title == null) {
      return Optional.empty();
    }
    final Optional<Revision> revision = page.revisions().stream().findFirst();
    final Optional<RevisionSlot> slot = revision.flatMap(Revision::mainSlot);
    final String content = slot.map(RevisionSlot::content).orElse(null);
    if (content == null) {
      return Optional.empty();
    }
    final String model =
        Objects.requireNonNullElse(
            slot.map(RevisionSlot::contentModel).orElse(null), ContentPage.WIKITEXT_MODEL);
    final int revisionId = revision.map(Revision::revId).orElse(0);
    return Optional.of(new ContentPage(pageId, namespace, title, revisionId, model, content));
  }
}
