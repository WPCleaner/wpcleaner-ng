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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMember;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.Revision;
import org.wpcleaner.api.api.query.prop.revisions.RevisionSlot;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.script.CategoryMembersSource;
import org.wpcleaner.application.bot.script.CheckWikiSource;
import org.wpcleaner.application.bot.script.LocalFilesSource;
import org.wpcleaner.application.bot.script.PageSource;
import org.wpcleaner.application.bot.script.WikiPagesSource;
import org.wpcleaner.lib.check.server.CheckWikiServer;

@SuppressWarnings("PMD.CouplingBetweenObjects")
public final class PageSourceReader {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
  private static final Path CURRENT_FOLDER = Path.of("");

  private final WikiDefinition wiki;
  private final List<Namespace> namespaces;
  private final PageTitleNormalizer titleNormalizer;
  private final LinkedPagesExtractor linksExtractor;
  private final CheckWikiServer checkWikiServer;
  private final WikiReader wikiReader;

  public PageSourceReader(
      final WikiDefinition wiki,
      final List<Namespace> namespaces,
      final LinkedPagesExtractor linksExtractor,
      final CheckWikiServer checkWikiServer,
      final WikiReader wikiReader) {
    this.wiki = wiki;
    this.namespaces = List.copyOf(namespaces);
    this.titleNormalizer = PageTitleNormalizer.of(namespaces);
    this.linksExtractor = linksExtractor;
    this.checkWikiServer = checkWikiServer;
    this.wikiReader = wikiReader;
  }

  public List<SourcePage> read(final PageSource source) throws IOException, InterruptedException {
    return switch (source) {
      case LocalFilesSource localFiles -> readLocalFiles(localFiles);
      case CheckWikiSource checkWiki -> readCheckWiki(checkWiki);
      case WikiPagesSource wikiPages -> readWikiPages(wikiPages);
      case CategoryMembersSource categoryMembers -> readCategoryMembers(categoryMembers);
    };
  }

  private List<SourcePage> readLocalFiles(final LocalFilesSource source) throws IOException {
    final List<SourcePage> pages = new ArrayList<>();
    for (final String pattern : source.files()) {
      for (final Path file : locateFiles(pattern)) {
        LOGGER.info("Extracting internal links from file {}", file);
        pages.addAll(
            toSourcePages(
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
            toSourcePages(
                titles.stream()
                    .flatMap(
                        title ->
                            titleNormalizer.normalize(title, CommonNamespaces.MAIN.id).stream())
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
        pages.addAll(toSourcePages(linksExtractor.extract(wiki, page.title(), content.get())));
      }
    }
    return List.copyOf(pages);
  }

  private List<SourcePage> readCategoryMembers(final CategoryMembersSource source)
      throws InterruptedException {
    final List<SourcePage> pages = new ArrayList<>();
    final Set<String> visitedCategories = new HashSet<>();
    final Deque<CategoryLevel> categories = new ArrayDeque<>();
    for (final String category : source.categories()) {
      titleNormalizer
          .normalize(category, CommonNamespaces.CATEGORY.id)
          .filter(title -> title.namespace() == CommonNamespaces.CATEGORY.id)
          .flatMap(this::formatTitle)
          .ifPresentOrElse(
              title -> categories.add(new CategoryLevel(title, 0)),
              () -> LOGGER.warn("Invalid category {}", category));
    }
    while (!categories.isEmpty()) {
      final CategoryLevel category = categories.removeFirst();
      if (visitedCategories.add(category.title())) {
        final boolean withSubcategories = category.depth() < source.depth();
        for (final CategoryMember member :
            wikiReader.retrieveMembers(category.title(), withSubcategories)) {
          addMember(member, category, categories, pages);
        }
      }
    }
    return List.copyOf(pages);
  }

  private static void addMember(
      final CategoryMember member,
      final CategoryLevel category,
      final Deque<CategoryLevel> categories,
      final List<SourcePage> pages) {
    final String title = member.title();
    if (title == null) {
      return;
    }
    if (member.ns() == CommonNamespaces.CATEGORY.id) {
      categories.add(new CategoryLevel(title, category.depth() + 1));
    } else {
      pages.add(new SourcePage(member.ns(), title));
    }
  }

  private List<SourcePage> toSourcePages(final List<PageTitle> titles) {
    return titles.stream()
        .flatMap(
            title ->
                formatTitle(title).map(text -> new SourcePage(title.namespace(), text)).stream())
        .toList();
  }

  private Optional<String> formatTitle(final PageTitle title) {
    return Namespace.findNamespace(namespaces, title.namespace())
        .map(Namespace::name)
        .map(prefix -> prefix.isEmpty() ? title.text() : prefix + ":" + title.text());
  }

  private record CategoryLevel(String title, int depth) {}
}
