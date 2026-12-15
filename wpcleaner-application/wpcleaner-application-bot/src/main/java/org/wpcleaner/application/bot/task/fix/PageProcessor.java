package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisFactory;
import org.wpcleaner.api.api.edit.Edit;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.Revision;
import org.wpcleaner.api.api.query.prop.revisions.RevisionSlot;
import org.wpcleaner.application.bot.content.ContentPage;
import org.wpcleaner.lib.check.CheckWikiSummary;

@Service
public class PageProcessor {

  public static final String SIMULATED = "simulated";
  private static final String SIMULATION_FILE_EXTENSION = ".txt";
  private static final String CHARACTERS_UNSAFE_IN_FILE_NAMES = "%/\\:*?\"<>|";
  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  private final CheckWikiSummary checkWikiSummary;
  private final PageAnalysisFactory analysisFactory;
  private final BotExclusionChecker exclusionChecker;
  private final PageFixer pageFixer;
  private final PageSaver pageSaver;

  public PageProcessor(
      final CheckWikiSummary checkWikiSummary,
      final PageAnalysisFactory analysisFactory,
      final BotExclusionChecker exclusionChecker,
      final PageFixer pageFixer,
      final PageSaver pageSaver) {
    this.checkWikiSummary = checkWikiSummary;
    this.analysisFactory = analysisFactory;
    this.exclusionChecker = exclusionChecker;
    this.pageFixer = pageFixer;
    this.pageSaver = pageSaver;
  }

  public void process(final FixRun run, final List<SourcePage> pages)
      throws IOException, InterruptedException {
    final List<Page> contents =
        run.wikiReader().retrieveContents(pages.stream().map(SourcePage::title).toList());
    for (final Page page : contents) {
      final Optional<Revision> revision = page.revisions().stream().findFirst();
      final Optional<RevisionSlot> slot = revision.flatMap(Revision::mainSlot);
      if (page.title() == null
          || page.ns() == null
          || slot.isEmpty()
          || slot.get().content() == null
          || !ContentPage.WIKITEXT_MODEL.equals(slot.get().contentModel())
          || revision.get().timestamp() == null) {
        LOGGER.warn("No wikitext content for page {}", page.title());
        continue;
      }
      process(
          run,
          new SourcePage(page.ns(), page.title()),
          Objects.requireNonNull(slot.get().content()),
          Objects.requireNonNull(revision.get().timestamp()));
    }
  }

  private void process(
      final FixRun run, final SourcePage page, final String text, final Instant timestamp)
      throws IOException {
    final Optional<FixedPage> fixed = fix(run, page, text);
    if (fixed.isEmpty()) {
      return;
    }
    final String algorithms = checkWikiSummary.names(run.wiki(), fixed.get().fixedAlgorithms());
    if (run.task().simulate()) {
      Files.writeString(
          run.simulationFolder().resolve(simulationFileName(page.title())),
          fixed.get().analysis().getText(),
          StandardCharsets.UTF_8);
      run.report().write(page, SIMULATED, algorithms);
      return;
    }
    final Optional<Edit> edit =
        pageSaver.save(
            fixed.get(), timestamp, "%s (%s)".formatted(run.task().comment(), algorithms));
    if (edit.isPresent()) {
      LOGGER.info("Saved {}: {}", page.title(), algorithms);
      run.report().write(page, Objects.toString(edit.get().newRevId()), algorithms);
    }
  }

  // A bug on one page must not stop the bot from fixing the other pages
  @SuppressWarnings("PMD.AvoidCatchingGenericException")
  private Optional<FixedPage> fix(final FixRun run, final SourcePage page, final String text) {
    try {
      final PageAnalysis analysis = analysisFactory.analysis(run.wiki(), page.title(), text);
      if (exclusionChecker.isExcluded(analysis, run.username())) {
        LOGGER.info("Page {} excludes the bot", page.title());
        return Optional.empty();
      }
      return pageFixer.fix(analysis, run.fixes());
    } catch (final RuntimeException e) {
      LOGGER.warn("Unable to fix {}: {}", page.title(), e.getMessage());
      return Optional.empty();
    }
  }

  private static String simulationFileName(final String title) {
    final StringBuilder fileName = new StringBuilder(title.length());
    title
        .codePoints()
        .forEach(
            codePoint -> {
              if (CHARACTERS_UNSAFE_IN_FILE_NAMES.indexOf(codePoint) >= 0) {
                fileName.append("%%%02X".formatted(codePoint));
              } else {
                fileName.appendCodePoint(codePoint);
              }
            });
    return fileName.append(SIMULATION_FILE_EXTENSION).toString();
  }
}
