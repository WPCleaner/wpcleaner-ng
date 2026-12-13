package org.wpcleaner.application.bot.content;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.application.bot.BotSpringBootTest;

@BotSpringBootTest
class ContentFileReaderTest {

  private static final List<ContentPage> PAGES =
      List.of(
          new ContentPage(3, 0, "Antoine Meillet", 300, "wikitext", "A <ref>b</ref> & [[c]]\nd"),
          new ContentPage(12, 14, "Catégorie:Linguiste", 1200, "wikitext", ""),
          new ContentPage(25, 8, "MediaWiki:Common.css", 2500, "css", "a { b: c; }"));
  private static final String NO_SEARCH_PATH = "";

  @Autowired private ContentFileReader reader;

  @TempDir private Path folder;

  @DisplayName("should stream the pages of a compressed content file")
  @Test
  void readPages() throws IOException {
    // GIVEN
    final Path file = givenContentFile();

    // WHEN
    final List<ContentPage> readPages = readAll(reader, file);

    // THEN
    Assertions.assertThat(readPages).isEqualTo(PAGES);
    Assertions.assertThat(readPages)
        .extracting(ContentPage::isWikitext)
        .containsExactly(true, true, false);
  }

  @DisplayName("should decompress bzip2 internally when no bzip2 executable is available")
  @Test
  void readPagesWithoutExternalBzip2() throws IOException {
    // GIVEN
    final Path file = givenContentFile();
    final ContentFileReader internalReader =
        new ContentFileReader(new ExternalBzip2(NO_SEARCH_PATH));

    // WHEN
    final List<ContentPage> readPages = readAll(internalReader, file);

    // THEN
    Assertions.assertThat(readPages).isEqualTo(PAGES);
  }

  @DisplayName("should fail on a compressed content file with a wrong checksum")
  @Test
  void rejectWrongChecksum() throws IOException {
    // GIVEN
    final Path file = givenContentFile();
    ContentFileWriter.corruptStreamChecksum(file);

    // WHEN / THEN
    Assertions.assertThatThrownBy(() -> readAll(reader, file)).isInstanceOf(IOException.class);
  }

  @DisplayName(
      "should fail on a compressed content file with a wrong checksum without bzip2 executable")
  @Test
  void rejectWrongChecksumWithoutExternalBzip2() throws IOException {
    // GIVEN
    final Path file = givenContentFile();
    ContentFileWriter.corruptStreamChecksum(file);
    final ContentFileReader internalReader =
        new ContentFileReader(new ExternalBzip2(NO_SEARCH_PATH));

    // WHEN / THEN
    Assertions.assertThatThrownBy(() -> readAll(internalReader, file))
        .isInstanceOf(IOException.class);
  }

  private Path givenContentFile() throws IOException {
    final Path file = folder.resolve("frwiki-2026-11-01-p1p25.xml.bz2");
    ContentFileWriter.write(file, PAGES);
    return file;
  }

  private static List<ContentPage> readAll(final ContentFileReader contentReader, final Path file)
      throws IOException {
    final List<ContentPage> readPages = new ArrayList<>();
    contentReader.read(file, readPages::add);
    return readPages;
  }
}
