package org.wpcleaner.application.bot.content;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.application.bot.BotSpringBootTest;

@BotSpringBootTest
class ExternalBzip2Test {

  private static final List<ContentPage> PAGES =
      List.of(new ContentPage(3, 0, "Antoine Meillet", 300, "wikitext", "A [[b]]"));

  @Autowired private ExternalBzip2 externalBzip2;

  @TempDir private Path folder;

  @DisplayName("should not decompress when no bzip2 executable is in the search path")
  @Test
  void noExecutable() throws IOException {
    // GIVEN
    final Path file = givenContentFile();

    // WHEN
    final Optional<InputStream> input = new ExternalBzip2(folder.toString()).open(file);

    // THEN
    Assertions.assertThat(input).isEmpty();
  }

  @DisplayName("should report the failure of bzip2 with its error output when the stream is closed")
  @Test
  void reportFailure() throws IOException {
    // GIVEN
    final Path file = givenContentFile();
    ContentFileWriter.corruptStreamChecksum(file);
    final Optional<InputStream> input = externalBzip2.open(file);
    Assumptions.assumeThat(input).as("bzip2 executable available").isPresent();

    // WHEN / THEN
    Assertions.assertThatThrownBy(() -> readAndClose(input.orElseThrow()))
        .isInstanceOf(IOException.class)
        .hasMessageStartingWith("bzip2 failed with exit code")
        .hasMessageContaining("Data integrity error");
  }

  private Path givenContentFile() throws IOException {
    final Path file = folder.resolve("frwiki-2026-11-01-p3p3.xml.bz2");
    ContentFileWriter.write(file, PAGES);
    return file;
  }

  private static void readAndClose(final InputStream input) throws IOException {
    try (input) {
      input.transferTo(OutputStream.nullOutputStream());
    }
  }
}
