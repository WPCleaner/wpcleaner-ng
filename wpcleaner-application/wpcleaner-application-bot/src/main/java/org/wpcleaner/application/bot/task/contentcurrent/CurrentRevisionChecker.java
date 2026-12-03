package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.Revision;
import org.wpcleaner.api.api.query.prop.revisions.RevisionSlot;
import org.wpcleaner.application.bot.content.ContentPage;

public final class CurrentRevisionChecker implements Callable<Void> {

  private static final long POLL_SECONDS = 1;

  private final CurrentPagesRetriever retriever;
  private final PageErrorsDetector detector;
  private final PageErrorsWriter writer;
  private final PageErrorsWriter falsePositivesWriter;
  private final int maxPageIds;
  private final BlockingQueue<CandidatePage> candidates = new LinkedBlockingQueue<>();
  private final List<Integer> changedPageIds = new ArrayList<>();
  private final AtomicLong pending = new AtomicLong();
  private final AtomicLong checked = new AtomicLong();
  private final AtomicLong withErrors = new AtomicLong();
  private final AtomicLong unchanged = new AtomicLong();
  private final AtomicBoolean finished = new AtomicBoolean();

  public CurrentRevisionChecker(
      final CurrentPagesRetriever retriever,
      final PageErrorsDetector detector,
      final PageErrorsWriter writer,
      final PageErrorsWriter falsePositivesWriter,
      final int maxPageIds) {
    this.retriever = retriever;
    this.detector = detector;
    this.writer = writer;
    this.falsePositivesWriter = falsePositivesWriter;
    this.maxPageIds = maxPageIds;
  }

  public void add(final CandidatePage candidate) {
    pending.incrementAndGet();
    candidates.add(candidate);
  }

  public void finish() {
    finished.set(true);
  }

  public long getPendingPages() {
    return pending.get();
  }

  public long getCheckedPages() {
    return checked.get();
  }

  public long getPagesWithErrors() {
    return withErrors.get();
  }

  public long getUnchangedPages() {
    return unchanged.get();
  }

  @Override
  public Void call() throws IOException, InterruptedException {
    final List<CandidatePage> batch = new ArrayList<>(maxPageIds);
    while (!isCompleted(batch)) {
      collect(batch);
      if (isReady(batch)) {
        checkRevisions(List.copyOf(batch));
        batch.clear();
      }
    }
    if (!changedPageIds.isEmpty()) {
      checkContents(List.copyOf(changedPageIds));
      changedPageIds.clear();
    }
    return null;
  }

  private boolean isCompleted(final List<CandidatePage> batch) {
    return finished.get() && candidates.isEmpty() && batch.isEmpty();
  }

  private boolean isReady(final List<CandidatePage> batch) {
    return batch.size() >= maxPageIds
        || (finished.get() && candidates.isEmpty() && !batch.isEmpty());
  }

  private void collect(final List<CandidatePage> batch) throws InterruptedException {
    final CandidatePage candidate = candidates.poll(POLL_SECONDS, TimeUnit.SECONDS);
    if (candidate != null) {
      batch.add(candidate);
      candidates.drainTo(batch, maxPageIds - batch.size());
    }
  }

  private void checkRevisions(final List<CandidatePage> batch)
      throws IOException, InterruptedException {
    final Map<Integer, Page> currentPages =
        retriever
            .retrieveCurrentRevisions(batch.stream().map(CandidatePage::pageId).toList())
            .stream()
            .filter(page -> page.pageId() != null)
            .collect(
                Collectors.toUnmodifiableMap(Page::pageId, Function.identity(), (page, _) -> page));
    for (final CandidatePage candidate : batch) {
      final Optional<Integer> currentRevisionId =
          Optional.ofNullable(currentPages.get(candidate.pageId()))
              .filter(page -> !page.missing())
              .flatMap(page -> page.revisions().stream().findFirst())
              .map(Revision::revId);
      if (currentRevisionId.isEmpty()) {
        markChecked(1);
      } else if (currentRevisionId.get() == candidate.revisionId()) {
        writeErrors(candidate.errors());
        unchanged.incrementAndGet();
        markChecked(1);
      } else {
        changedPageIds.add(candidate.pageId());
      }
    }
    while (changedPageIds.size() >= maxPageIds) {
      final List<Integer> changedBatch = changedPageIds.subList(0, maxPageIds);
      checkContents(List.copyOf(changedBatch));
      changedBatch.clear();
    }
  }

  private void checkContents(final List<Integer> batch) throws IOException, InterruptedException {
    final List<Page> pages = retriever.retrieveCurrentContents(batch);
    for (final Page page : pages) {
      final Optional<ContentPage> current = toContentPage(page);
      if (current.isPresent()) {
        checkPage(current.get());
      }
      markChecked(1);
    }
    markChecked(Math.max(0, batch.size() - pages.size()));
  }

  private void markChecked(final int count) {
    checked.addAndGet(count);
    pending.addAndGet(-count);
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

  private void checkPage(final ContentPage page) throws IOException {
    final List<ReportedError> errors = detector.detect(page);
    if (!errors.isEmpty()) {
      writeErrors(new PageErrors(page.id(), page.namespace(), page.title(), errors));
    }
  }

  private void writeErrors(final PageErrors errors) throws IOException {
    final PageErrors realErrors = errors.filter(error -> !error.falsePositive());
    if (!realErrors.errors().isEmpty()) {
      writer.write(realErrors);
      withErrors.incrementAndGet();
    }
    final PageErrors falsePositives = errors.filter(ReportedError::falsePositive);
    if (!falsePositives.errors().isEmpty()) {
      falsePositivesWriter.write(falsePositives);
    }
  }
}
