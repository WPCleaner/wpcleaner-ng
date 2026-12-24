package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.wpcleaner.application.bot.utils.Futures;

final class BackgroundAnalysis implements AutoCloseable {

  private static final String THREAD_NAME = "current-revision-analysis";

  private final ExecutorService executor =
      Executors.newSingleThreadExecutor(Thread.ofPlatform().name(THREAD_NAME).factory());
  private final List<Future<Void>> submitted = new ArrayList<>();

  void submit(final Analysis analysis) {
    submitted.add(executor.submit(toCallable(analysis)));
  }

  void awaitCompletion() throws IOException, InterruptedException {
    try {
      for (final Future<Void> analysis : submitted) {
        Futures.waitFor(analysis);
      }
    } finally {
      submitted.clear();
    }
  }

  private static Callable<Void> toCallable(final Analysis analysis) {
    return () -> {
      analysis.run();
      return null;
    };
  }

  @FunctionalInterface
  interface Analysis {

    void run() throws IOException;
  }

  @Override
  public void close() {
    executor.close();
  }
}
