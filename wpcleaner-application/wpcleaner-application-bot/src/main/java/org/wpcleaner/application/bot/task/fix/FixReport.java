package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;

public final class FixReport implements AutoCloseable {

  private static final char WIKITEXT_LINE_END = '\n';

  private final BufferedWriter writer;

  public FixReport(final Path file) throws IOException {
    this.writer =
        Files.newBufferedWriter(
            file, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
  }

  public void write(final SourcePage page, final String result, final String algorithms)
      throws IOException {
    writer.write(
        "* %s (%s): %s"
            .formatted(
                InternalLinkBuilder.to(page.title())
                    .withColon(page.namespace() != CommonNamespaces.MAIN.id)
                    .build(),
                result,
                algorithms));
    writer.write(WIKITEXT_LINE_END);
    writer.flush();
  }

  @Override
  public void close() throws IOException {
    writer.close();
  }
}
