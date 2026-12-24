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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.script.LocalFilesSource;

public final class LocalFilesReader {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
  private static final Path CURRENT_FOLDER = Path.of("");

  private final WikiDefinition wiki;
  private final SourcePageTitles sourcePageTitles;
  private final LinkedPagesExtractor linksExtractor;

  public LocalFilesReader(
      final WikiDefinition wiki,
      final SourcePageTitles sourcePageTitles,
      final LinkedPagesExtractor linksExtractor) {
    this.wiki = wiki;
    this.sourcePageTitles = sourcePageTitles;
    this.linksExtractor = linksExtractor;
  }

  public List<SourcePage> read(final LocalFilesSource source) throws IOException {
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
}
