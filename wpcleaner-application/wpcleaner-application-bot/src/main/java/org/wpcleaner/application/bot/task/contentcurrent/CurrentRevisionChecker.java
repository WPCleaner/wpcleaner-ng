package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import org.wpcleaner.application.bot.content.ContentPage;
import org.wpcleaner.lib.check.CheckErrorStatus;

public final class CurrentRevisionChecker implements Callable<Void> {

  private static final long POLL_SECONDS = 1;

  private final CurrentPagesRetriever retriever;
  private final PageErrorsDetector detector;
  private final PageErrorsWriters writers;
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
      final PageErrorsWriters writers,
      final int maxPageIds) {
    this.retriever = retriever;
    this.detector = detector;
    this.writers = writers;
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
    try (BackgroundAnalysis analysis = new BackgroundAnalysis()) {
      final List<CandidatePage> batch = new ArrayList<>(maxPageIds);
      while (!isCompleted(batch)) {
        collect(batch);
        if (isReady(batch)) {
          checkRevisions(List.copyOf(batch), analysis);
          batch.clear();
        }
      }
      if (!changedPageIds.isEmpty()) {
        checkContents(List.copyOf(changedPageIds), analysis);
        changedPageIds.clear();
      }
      analysis.awaitCompletion();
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

  private void checkRevisions(final List<CandidatePage> batch, final BackgroundAnalysis analysis)
      throws IOException, InterruptedException {
    final Map<Integer, Page> currentPages =
        retriever
            .retrieveCurrentRevisions(batch.stream().map(CandidatePage::pageId).toList())
            .stream()
            .filter(page -> page.pageId() != null)
            .collect(
                Collectors.toUnmodifiableMap(Page::pageId, Function.identity(), (page, _) -> page));
    final List<CandidatePage> unchangedCandidates = new ArrayList<>();
    for (final CandidatePage candidate : batch) {
      final Optional<Integer> currentRevisionId =
          Optional.ofNullable(currentPages.get(candidate.pageId()))
              .filter(page -> !page.missing())
              .flatMap(page -> page.revisions().stream().findFirst())
              .map(Revision::revId);
      if (currentRevisionId.isEmpty()) {
        markChecked(1);
      } else if (currentRevisionId.get() == candidate.revisionId()) {
        unchangedCandidates.add(candidate);
      } else {
        changedPageIds.add(candidate.pageId());
      }
    }
    analysis.submit(() -> writeUnchanged(unchangedCandidates));
    while (changedPageIds.size() >= maxPageIds) {
      final List<Integer> changedBatch = changedPageIds.subList(0, maxPageIds);
      checkContents(List.copyOf(changedBatch), analysis);
      changedBatch.clear();
    }
  }

  private void writeUnchanged(final List<CandidatePage> unchangedCandidates) throws IOException {
    for (final CandidatePage candidate : unchangedCandidates) {
      writeErrors(candidate.errors());
      unchanged.incrementAndGet();
      markChecked(1);
    }
  }

  private void checkContents(final List<Integer> batch, final BackgroundAnalysis analysis)
      throws IOException, InterruptedException {
    final List<ContentPage> pages = retriever.retrieveCurrentContents(batch);
    analysis.awaitCompletion();
    analysis.submit(() -> checkPages(pages, batch.size()));
  }

  private void checkPages(final List<ContentPage> pages, final int requestedPages)
      throws IOException {
    for (final ContentPage page : pages) {
      checkPage(page);
    }
    markChecked(requestedPages);
  }

  private void markChecked(final int count) {
    checked.addAndGet(count);
    pending.addAndGet(-count);
  }

  private void checkPage(final ContentPage page) throws IOException {
    final List<ReportedError> errors = detector.detect(page);
    if (!errors.isEmpty()) {
      writeErrors(new PageErrors(page.id(), page.namespace(), page.title(), errors));
    }
  }

  private void writeErrors(final PageErrors errors) throws IOException {
    for (final CheckErrorStatus status : CheckErrorStatus.values()) {
      final PageErrors errorsWithStatus = errors.filter(error -> error.status() == status);
      if (!errorsWithStatus.errors().isEmpty()) {
        writers.forStatus(status).write(errorsWithStatus);
        if (status == CheckErrorStatus.ERROR) {
          withErrors.incrementAndGet();
        }
      }
    }
  }
}
