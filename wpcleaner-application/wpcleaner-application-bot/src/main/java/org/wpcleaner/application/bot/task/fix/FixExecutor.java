package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.CurrentUserService;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.request.RequestLimits;
import org.wpcleaner.application.bot.request.RequestLimitsProvider;
import org.wpcleaner.application.bot.script.FixTask;
import org.wpcleaner.application.bot.script.PageSource;
import org.wpcleaner.application.bot.task.TaskContext;

@Service
public class FixExecutor {

  public static final String REPORT_FILE_SUFFIX = "-fix-report.txt";
  public static final String SIMULATION_FOLDER_SUFFIX = "-fix-simulation";
  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  private final CurrentUserService currentUserService;
  private final FixesSelector fixesSelector;
  private final RequestLimitsProvider limitsProvider;
  private final PageProcessor pageProcessor;
  private final ReaderFactory readerFactory;

  public FixExecutor(
      final CurrentUserService currentUserService,
      final FixesSelector fixesSelector,
      final RequestLimitsProvider limitsProvider,
      final PageProcessor pageProcessor,
      final ReaderFactory readerFactory) {
    this.currentUserService = currentUserService;
    this.fixesSelector = fixesSelector;
    this.limitsProvider = limitsProvider;
    this.pageProcessor = pageProcessor;
    this.readerFactory = readerFactory;
  }

  public void execute(final FixTask task, final TaskContext context)
      throws IOException, InterruptedException {
    final WikiDefinition wiki = context.wiki();
    final RequestLimits limits = limitsProvider.getLimits();
    final WikiReader wikiReader = readerFactory.wikiReader(wiki, limits);
    final PageSourceReader sourceReader = readerFactory.pageSourceReader(wiki, wikiReader);
    final SelectedFixes fixes = fixesSelector.selectFixes(task, context);
    Files.createDirectories(context.outputFolder());
    final Path simulationFolder =
        context.outputFolder().resolve(wiki.code() + SIMULATION_FOLDER_SUFFIX);
    final Path reportFile = context.outputFolder().resolve(wiki.code() + REPORT_FILE_SUFFIX);
    if (context.startFirstTaskOfType(FixTask.class)) {
      emptyOutput(reportFile, simulationFolder);
    }
    if (task.simulate()) {
      Files.createDirectories(simulationFolder);
    }
    try (FixReport report = new FixReport(reportFile)) {
      final FixRun run =
          new FixRun(
              task,
              fixes,
              wiki,
              wikiReader,
              report,
              simulationFolder,
              currentUserService.getCurrentUser().username());
      for (final PageSource source : task.sources()) {
        final List<SourcePage> pages =
            sourceReader.read(source).stream()
                .filter(page -> task.acceptsNamespace(page.namespace()))
                .toList();
        LOGGER.info("Processing {} pages from source {}", pages.size(), source);
        for (int start = 0; start < pages.size(); start += limits.maxPageIds()) {
          pageProcessor.process(
              run, pages.subList(start, Math.min(pages.size(), start + limits.maxPageIds())));
        }
      }
    }
    LOGGER.info("Fix report written in {}", reportFile);
  }

  private static void emptyOutput(final Path reportFile, final Path simulationFolder)
      throws IOException {
    Files.deleteIfExists(reportFile);
    if (Files.isDirectory(simulationFolder)) {
      try (Stream<Path> simulationFiles = Files.list(simulationFolder)) {
        for (final Path simulationFile : simulationFiles.toList()) {
          Files.delete(simulationFile);
        }
      }
    }
  }
}
