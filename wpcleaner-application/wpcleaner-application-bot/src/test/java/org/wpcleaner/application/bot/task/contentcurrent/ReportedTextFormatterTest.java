package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReportedTextFormatterTest {

  @DisplayName("should display the reported text between nowiki tags")
  @Test
  void formatText() {
    // WHEN
    final String formatted = ReportedTextFormatter.format("[[Paris]] {{x}} ''y''");

    // THEN
    Assertions.assertThat(formatted).isEqualTo("<nowiki>[[Paris]] {{x}} ''y''</nowiki>");
  }

  @DisplayName("should escape the characters that would change the displayed text")
  @Test
  void formatSpecialCharacters() {
    // WHEN
    final String formatted = ReportedTextFormatter.format("a&amp;b <ref>c</nowiki>");

    // THEN
    Assertions.assertThat(formatted)
        .isEqualTo("<nowiki>a&amp;amp;b &lt;ref>c&lt;/nowiki></nowiki>");
  }

  @DisplayName("should replace the line breaks with a symbol")
  @Test
  void formatLineBreaks() {
    // WHEN
    final String formatted = ReportedTextFormatter.format("a\nb\r\nc\rd");

    // THEN
    Assertions.assertThat(formatted).isEqualTo("<nowiki>a↵b↵c↵d</nowiki>");
  }

  @DisplayName("should replace the invisible characters with a placeholder")
  @Test
  void formatInvisibleCharacters() {
    // WHEN
    final String formatted =
        ReportedTextFormatter.format("a\u00A0b\u00ADc\u200Bd\u200Ee\uFEFFf\u007Fg");

    // THEN
    Assertions.assertThat(formatted)
        .isEqualTo("<nowiki>a[NBSP]b[SHY]c[0WS]d[LRM]e[BOM]f[DEL]g</nowiki>");
  }

  @DisplayName("should replace the characters of the private use areas with a placeholder")
  @Test
  void formatPrivateUseCharacters() {
    // WHEN
    final String formatted =
        ReportedTextFormatter.format(
            "a\uE000b" + Character.toString(0xF0000) + "c" + Character.toString(0x100000) + "d😀");

    // THEN
    Assertions.assertThat(formatted).isEqualTo("<nowiki>a[PUA]b[PUA_A]c[PUA_B]d😀</nowiki>");
  }
}
