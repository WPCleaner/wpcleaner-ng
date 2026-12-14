package org.wpcleaner.application.bot.content;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.File;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ExternalBzip2 {

  private static final Logger LOGGER = LoggerFactory.getLogger(ExternalBzip2.class);
  private static final List<String> EXECUTABLE_NAMES = List.of("bzip2", "bzip2.exe");
  private static final String DECOMPRESS_TO_STANDARD_OUTPUT = "-dc";
  private static final int SUCCESS = 0;

  private final Optional<Path> executable;

  public ExternalBzip2() {
    this(Objects.requireNonNullElse(System.getenv("PATH"), ""));
  }

  ExternalBzip2(final String searchPath) {
    executable = findExecutable(searchPath);
    executable.ifPresentOrElse(
        path -> LOGGER.info("Decompressing bzip2 files with {}", path),
        () -> LOGGER.info("No bzip2 executable found, decompressing bzip2 files internally"));
  }

  public Optional<InputStream> open(final Path file) throws IOException {
    if (executable.isEmpty()) {
      return Optional.empty();
    }
    final Process process =
        new ProcessBuilder(
                executable.get().toString(), DECOMPRESS_TO_STANDARD_OUTPUT, file.toString())
            .start();
    return Optional.of(new ProcessOutputStream(process, file));
  }

  private static Optional<Path> findExecutable(final String searchPath) {
    return Arrays.stream(searchPath.split(File.pathSeparator))
        .filter(folder -> !folder.isBlank())
        .flatMap(folder -> EXECUTABLE_NAMES.stream().map(name -> Path.of(folder, name)))
        .filter(path -> Files.isRegularFile(path) && Files.isExecutable(path))
        .findFirst();
  }

  private static final class ProcessOutputStream extends FilterInputStream {

    private final Process process;
    private final Path file;
    private boolean endReached;

    private ProcessOutputStream(final Process process, final Path file) {
      super(process.getInputStream());
      this.process = process;
      this.file = file;
    }

    @Override
    public int read() throws IOException {
      return recordEnd(super.read());
    }

    @Override
    public int read(final byte[] buffer, final int offset, final int length) throws IOException {
      return recordEnd(super.read(buffer, offset, length));
    }

    private int recordEnd(final int result) {
      endReached = endReached || result < 0;
      return result;
    }

    @Override
    public void close() throws IOException {
      if (!endReached) {
        process.destroy();
      }
      super.close();
      try (InputStream errorOutput = process.getErrorStream()) {
        if (endReached) {
          checkExitCode(errorOutput);
        }
      }
    }

    private void checkExitCode(final InputStream errorOutput) throws IOException {
      try {
        final int exitCode = process.waitFor();
        if (exitCode != SUCCESS) {
          throw new IOException(
              "bzip2 failed with exit code %d on %s: %s"
                  .formatted(exitCode, file, readErrorOutput(errorOutput)));
        }
      } catch (final InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("Interrupted while waiting for bzip2 on " + file, e);
      }
    }

    private static String readErrorOutput(final InputStream errorOutput) throws IOException {
      return new String(errorOutput.readAllBytes(), Charset.defaultCharset()).strip();
    }
  }
}
