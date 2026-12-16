package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.Revision;
import org.wpcleaner.api.api.query.prop.revisions.RevisionSlot;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.script.CategoryMembersSource;
import org.wpcleaner.application.bot.script.CheckWikiSource;
import org.wpcleaner.application.bot.script.LintSource;
import org.wpcleaner.application.bot.script.LocalFilesSource;
import org.wpcleaner.application.bot.script.PageSource;
import org.wpcleaner.application.bot.script.WikiPagesSource;
import org.wpcleaner.lib.check.server.CheckWikiServer;

public final class PageSourceReader {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
  private static final Path CURRENT_FOLDER = Path.of("");

  private final WikiDefinition wiki;
  private final SourcePageTitles sourcePageTitles;
  private final LinkedPagesExtractor linksExtractor;
  private final CheckWikiServer checkWikiServer;
  private final WikiReader wikiReader;
  private final CategoryMembersReader categoryMembersReader;

  public PageSourceReader(
      final WikiDefinition wiki,
      final List<Namespace> namespaces,
      final LinkedPagesExtractor linksExtractor,
      final CheckWikiServer checkWikiServer,
      final WikiReader wikiReader) {
    this.wiki = wiki;
    this.sourcePageTitles = new SourcePageTitles(namespaces);
    this.linksExtractor = linksExtractor;
    this.checkWikiServer = checkWikiServer;
    this.wikiReader = wikiReader;
    this.categoryMembersReader = new CategoryMembersReader(sourcePageTitles, wikiReader);
  }

  public List<SourcePage> read(final PageSource source) throws IOException, InterruptedException {
    return switch (source) {
      case LocalFilesSource localFiles -> readLocalFiles(localFiles);
      case CheckWikiSource checkWiki -> readCheckWiki(checkWiki);
      case WikiPagesSource wikiPages -> readWikiPages(wikiPages);
      case CategoryMembersSource categoryMembers -> categoryMembersReader.read(categoryMembers);
      case LintSource lint -> readLint(lint);
    };
  }

  private List<SourcePage> readLocalFiles(final LocalFilesSource source) throws IOException {
    final List<SourcePage> pages = new ArrayList<>();
    for (final String pattern : source.files()) {
      for (final Path file : locateFiles(pattern)) {
        LOGGER.info("Extracting internal links from file {}", file);
        pages.addAll(
            sourcePageTitles.toSourcePages(
                linksExtractor.extract(
                    wiki,
                    file.getFileName().toString(),
                    Files.readString(file, StandardCharsets.UTF_8))));
      }
    }
    return List.copyOf(pages);
  }

  private static List<Path> locateFiles(final String pattern) throws IOException {
    final int folderEnd =
        Math.max(pattern.lastIndexOf('/'), pattern.lastIndexOf(File.separatorChar));
    final Path folder =
        folderEnd < 0 ? CURRENT_FOLDER : Path.of(pattern.substring(0, folderEnd + 1));
    final String fileNamePattern = pattern.substring(folderEnd + 1);
    final List<Path> files = new ArrayList<>();
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder, fileNamePattern)) {
      stream.forEach(files::add);
    }
    if (files.isEmpty()) {
      LOGGER.warn("No file matching {}", pattern);
    }
    return files.stream().filter(Files::isRegularFile).sorted().toList();
  }

  private List<SourcePage> readCheckWiki(final CheckWikiSource source) {
    final List<SourcePage> pages = new ArrayList<>();
    for (final Integer algorithm : source.algorithms()) {
      try {
        final List<String> titles =
            checkWikiServer.retrievePages(wiki, algorithm, CheckWikiServer.MAX_LISTED_PAGES);
        LOGGER.info("Check Wiki lists {} pages for error {}", titles.size(), algorithm);
        pages.addAll(
            sourcePageTitles.toSourcePages(
                titles.stream()
                    .flatMap(
                        title ->
                            sourcePageTitles.normalize(title, CommonNamespaces.MAIN.id).stream())
                    .toList()));
      } catch (final RestClientException e) {
        LOGGER.warn("Unable to retrieve the pages of error {}: {}", algorithm, e.getMessage());
      }
    }
    return List.copyOf(pages);
  }

  private List<SourcePage> readWikiPages(final WikiPagesSource source) throws InterruptedException {
    final List<SourcePage> pages = new ArrayList<>();
    for (final Page page : wikiReader.retrieveContents(source.pages())) {
      final Optional<String> content =
          page.revisions().stream()
              .findFirst()
              .flatMap(Revision::mainSlot)
              .map(RevisionSlot::content);
      if (page.title() == null || content.isEmpty()) {
        LOGGER.warn("No content for page {}", page.title());
      } else {
        LOGGER.info("Extracting internal links from page {}", page.title());
        pages.addAll(
            sourcePageTitles.toSourcePages(
                linksExtractor.extract(wiki, page.title(), content.get())));
      }
    }
    return List.copyOf(pages);
  }

  private List<SourcePage> readLint(final LintSource source) throws InterruptedException {
    final List<SourcePage> pages =
        wikiReader.retrieveLintErrors(source.category(), source.maxErrors()).stream()
            .map(error -> new SourcePage(error.namespace(), error.title()))
            .distinct()
            .toList();
    LOGGER.info("Linter lists {} pages for category {}", pages.size(), source.category());
    return pages;
  }
}
