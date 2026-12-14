package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisFactory;
import org.wpcleaner.api.api.CurrentUserService;
import org.wpcleaner.api.api.edit.Edit;
import org.wpcleaner.api.api.query.list.categorymembers.ApiCategoryMembers;
import org.wpcleaner.api.api.query.prop.revisions.ApiRevisions;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.Revision;
import org.wpcleaner.api.api.query.prop.revisions.RevisionSlot;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.content.ContentPage;
import org.wpcleaner.application.bot.request.RequestLimits;
import org.wpcleaner.application.bot.request.RequestLimitsProvider;
import org.wpcleaner.application.bot.script.FixTask;
import org.wpcleaner.application.bot.script.PageSource;
import org.wpcleaner.application.bot.task.TaskContext;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckAlgorithmRegistry;
import org.wpcleaner.lib.check.CheckWikiSummary;
import org.wpcleaner.lib.check.server.CheckWikiServer;

@Service
@SuppressWarnings("PMD.CouplingBetweenObjects")
public class FixExecutor {

  public static final String REPORT_FILE_SUFFIX = "-fix-report.txt";
  public static final String SIMULATION_FOLDER_SUFFIX = "-fix-simulation";
  public static final String SIMULATED = "simulated";
  private static final String SIMULATION_FILE_EXTENSION = ".txt";
  private static final String CHARACTERS_UNSAFE_IN_FILE_NAMES = "%/\\:*?\"<>|";
  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  private final ApiCategoryMembers apiCategoryMembers;
  private final ApiRevisions apiRevisions;
  private final CheckAlgorithmRegistry algorithmRegistry;
  private final CheckWikiServer checkWikiServer;
  private final CheckWikiSummary checkWikiSummary;
  private final CurrentUserService currentUserService;
  private final NamespaceRepository namespaceRepository;
  private final PageAnalysisFactory analysisFactory;
  private final RequestLimitsProvider limitsProvider;
  private final BotExclusionChecker exclusionChecker;
  private final LinkedPagesExtractor linksExtractor;
  private final PageFixer pageFixer;
  private final PageSaver pageSaver;

  @SuppressWarnings("PMD.ExcessiveParameterList")
  public FixExecutor(
      final ApiCategoryMembers apiCategoryMembers,
      final ApiRevisions apiRevisions,
      final CheckAlgorithmRegistry algorithmRegistry,
      final CheckWikiServer checkWikiServer,
      final CheckWikiSummary checkWikiSummary,
      final CurrentUserService currentUserService,
      final NamespaceRepository namespaceRepository,
      final PageAnalysisFactory analysisFactory,
      final RequestLimitsProvider limitsProvider,
      final BotExclusionChecker exclusionChecker,
      final LinkedPagesExtractor linksExtractor,
      final PageFixer pageFixer,
      final PageSaver pageSaver) {
    this.apiCategoryMembers = apiCategoryMembers;
    this.apiRevisions = apiRevisions;
    this.algorithmRegistry = algorithmRegistry;
    this.checkWikiServer = checkWikiServer;
    this.checkWikiSummary = checkWikiSummary;
    this.currentUserService = currentUserService;
    this.namespaceRepository = namespaceRepository;
    this.analysisFactory = analysisFactory;
    this.limitsProvider = limitsProvider;
    this.exclusionChecker = exclusionChecker;
    this.linksExtractor = linksExtractor;
    this.pageFixer = pageFixer;
    this.pageSaver = pageSaver;
  }

  public void execute(final FixTask task, final TaskContext context)
      throws IOException, InterruptedException {
    final WikiDefinition wiki = context.wiki();
    final RequestLimits limits = limitsProvider.getLimits();
    final WikiReader wikiReader = new WikiReader(wiki, apiRevisions, apiCategoryMembers, limits);
    final PageSourceReader sourceReader =
        new PageSourceReader(
            wiki,
            namespaceRepository.getNamespaces(wiki),
            linksExtractor,
            checkWikiServer,
            wikiReader);
    final SelectedFixes fixes = selectFixes(task);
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
      final PageProcessor processor =
          new PageProcessor(task, fixes, wiki, wikiReader, report, simulationFolder);
      for (final PageSource source : task.sources()) {
        final List<SourcePage> pages =
            sourceReader.read(source).stream()
                .filter(page -> task.acceptsNamespace(page.namespace()))
                .toList();
        LOGGER.info("Processing {} pages from source {}", pages.size(), source);
        for (int start = 0; start < pages.size(); start += limits.maxPageIds()) {
          processor.process(
              pages.subList(start, Math.min(pages.size(), start + limits.maxPageIds())));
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

  private SelectedFixes selectFixes(final FixTask task) {
    return new SelectedFixes(
        findAlgorithms(task.changes().algorithms()),
        findAlgorithms(task.changes().additionalAlgorithms()),
        task.changes().formatting());
  }

  private List<CheckAlgorithm> findAlgorithms(final List<Integer> numbers) {
    return numbers.stream()
        .map(
            number ->
                algorithmRegistry
                    .findAlgorithm(number)
                    .orElseThrow(
                        () ->
                            new IllegalArgumentException("Unknown algorithm %d".formatted(number))))
        .toList();
  }

  private final class PageProcessor {

    private final FixTask task;
    private final SelectedFixes fixes;
    private final WikiDefinition wiki;
    private final WikiReader wikiReader;
    private final FixReport report;
    private final Path simulationFolder;
    private final String username;

    private PageProcessor(
        final FixTask task,
        final SelectedFixes fixes,
        final WikiDefinition wiki,
        final WikiReader wikiReader,
        final FixReport report,
        final Path simulationFolder) {
      this.task = task;
      this.fixes = fixes;
      this.wiki = wiki;
      this.wikiReader = wikiReader;
      this.report = report;
      this.simulationFolder = simulationFolder;
      this.username = currentUserService.getCurrentUser().username();
    }

    private void process(final List<SourcePage> pages) throws IOException, InterruptedException {
      final List<Page> contents =
          wikiReader.retrieveContents(pages.stream().map(SourcePage::title).toList());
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
            new SourcePage(page.ns(), page.title()),
            Objects.requireNonNull(slot.get().content()),
            Objects.requireNonNull(revision.get().timestamp()));
      }
    }

    private void process(final SourcePage page, final String text, final Instant timestamp)
        throws IOException {
      final Optional<FixedPage> fixed = fix(page, text);
      if (fixed.isEmpty()) {
        return;
      }
      final String algorithms = checkWikiSummary.names(wiki, fixed.get().fixedAlgorithms());
      if (task.simulate()) {
        Files.writeString(
            simulationFolder.resolve(simulationFileName(page.title())),
            fixed.get().analysis().getText(),
            StandardCharsets.UTF_8);
        report.write(page, SIMULATED, algorithms);
        return;
      }
      final Optional<Edit> edit =
          pageSaver.save(fixed.get(), timestamp, "%s (%s)".formatted(task.comment(), algorithms));
      if (edit.isPresent()) {
        LOGGER.info("Saved {}: {}", page.title(), algorithms);
        report.write(page, Objects.toString(edit.get().newRevId()), algorithms);
      }
    }

    @SuppressWarnings("PMD.AvoidCatchingGenericException")
    private Optional<FixedPage> fix(final SourcePage page, final String text) {
      try {
        final PageAnalysis analysis = analysisFactory.analysis(wiki, page.title(), text);
        if (exclusionChecker.isExcluded(analysis, username)) {
          LOGGER.info("Page {} excludes the bot", page.title());
          return Optional.empty();
        }
        return pageFixer.fix(analysis, fixes);
      } catch (final RuntimeException e) {
        LOGGER.warn("Unable to fix {}: {}", page.title(), e.getMessage());
        return Optional.empty();
      }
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
