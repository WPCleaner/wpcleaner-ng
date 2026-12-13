package org.wpcleaner.application.bot.content;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream;

public final class ContentFileWriter {

  private static final long STREAM_END_MARKER = 0x177245385090L;
  private static final int STREAM_END_MARKER_BITS = 48;
  private static final int CRC_BITS = 32;

  private ContentFileWriter() {}

  public static void write(final Path file, final List<ContentPage> pages) throws IOException {
    final StringBuilder xml =
        new StringBuilder(
            """
            <mediawiki xmlns="http://www.mediawiki.org/xml/export-0.11/" version="0.11">
              <siteinfo>
                <dbname>frwiki</dbname>
                <namespaces>
                  <namespace key="0" case="first-letter" />
                </namespaces>
              </siteinfo>
            """);
    for (final ContentPage page : pages) {
      xml.append(
          """
            <page>
              <title>%s</title>
              <ns>%d</ns>
              <id>%d</id>
              <revision>
                <id>%d</id>
                <timestamp>2026-10-18T03:45:29Z</timestamp>
                <contributor>
                  <username>Somebody</username>
                  <id>3662548</id>
                </contributor>
                <model>%s</model>
                <format>text/x-wiki</format>
                <text bytes="%d" xml:space="preserve">%s</text>
              </revision>
            </page>
          """
              .formatted(
                  escape(page.title()),
                  page.namespace(),
                  page.id(),
                  page.revisionId(),
                  page.model(),
                  page.text().length(),
                  escape(page.text())));
    }
    xml.append("</mediawiki>\n");
    try (OutputStream output = new BZip2CompressorOutputStream(Files.newOutputStream(file))) {
      output.write(xml.toString().getBytes(StandardCharsets.UTF_8));
    }
  }

  public static void corruptStreamChecksum(final Path file) throws IOException {
    final byte[] content = Files.readAllBytes(file);
    final int checksumLastBit =
        findStreamEndMarker(content) + STREAM_END_MARKER_BITS + CRC_BITS - 1;
    content[checksumLastBit / Byte.SIZE] ^=
        (byte) (1 << (Byte.SIZE - 1 - checksumLastBit % Byte.SIZE));
    Files.write(file, content);
  }

  private static int findStreamEndMarker(final byte[] content) {
    for (int bit = content.length * Byte.SIZE - STREAM_END_MARKER_BITS; bit >= 0; bit--) {
      if (readBits(content, bit, STREAM_END_MARKER_BITS) == STREAM_END_MARKER) {
        return bit;
      }
    }
    throw new IllegalArgumentException("No bzip2 stream end marker");
  }

  private static long readBits(final byte[] content, final int firstBit, final int count) {
    long value = 0;
    for (int bit = firstBit; bit < firstBit + count; bit++) {
      final int byteValue = content[bit / Byte.SIZE] & 0xFF;
      value = (value << 1) | ((byteValue >> (Byte.SIZE - 1 - bit % Byte.SIZE)) & 1);
    }
    return value;
  }

  private static String escape(final String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
