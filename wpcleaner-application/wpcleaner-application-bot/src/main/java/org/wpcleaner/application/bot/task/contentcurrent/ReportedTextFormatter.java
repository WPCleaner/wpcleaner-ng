package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;

public final class ReportedTextFormatter {

  private static final String NOWIKI_START = "<nowiki>";
  private static final String NOWIKI_END = "</nowiki>";
  private static final char NEW_LINE_SYMBOL = '↵';
  private static final Map<Integer, String> PLACEHOLDERS =
      Map.ofEntries(
          Map.entry(0x007F, "[DEL]"),
          Map.entry(0x00A0, "[NBSP]"),
          Map.entry(0x00AD, "[SHY]"),
          Map.entry(0x2004, "[3EM]"),
          Map.entry(0x2005, "[4EM]"),
          Map.entry(0x2006, "[6EM]"),
          Map.entry(0x2007, "[FS]"),
          Map.entry(0x2008, "[PS]"),
          Map.entry(0x200B, "[0WS]"),
          Map.entry(0x200E, "[LRM]"),
          Map.entry(0x200F, "[RLM]"),
          Map.entry(0x2028, "[LS]"),
          Map.entry(0x202A, "[LRE]"),
          Map.entry(0x202B, "[RLE]"),
          Map.entry(0x202C, "[POPD]"),
          Map.entry(0x202D, "[LRO]"),
          Map.entry(0x202E, "[RLO]"),
          Map.entry(0xFEFF, "[BOM]"),
          Map.entry(0xFFFC, "[ORC]"));
  private static final String PRIVATE_USE_AREA = "[PUA]";
  private static final String SUPPLEMENTARY_PRIVATE_USE_AREA_A = "[PUA_A]";
  private static final String SUPPLEMENTARY_PRIVATE_USE_AREA_B = "[PUA_B]";

  private ReportedTextFormatter() {}

  public static String format(final String text) {
    final StringBuilder result = new StringBuilder(text.length() + NOWIKI_START.length() * 2);
    result.append(NOWIKI_START);
    int index = 0;
    while (index < text.length()) {
      final int codePoint = text.codePointAt(index);
      switch (codePoint) {
        case '&' -> result.append("&amp;");
        case '<' -> result.append("&lt;");
        case '\n' -> result.append(NEW_LINE_SYMBOL);
        case '\r' -> {
          if (index + 1 >= text.length() || text.charAt(index + 1) != '\n') {
            result.append(NEW_LINE_SYMBOL);
          }
        }
        default -> appendVisible(result, codePoint);
      }
      index += Character.charCount(codePoint);
    }
    return result.append(NOWIKI_END).toString();
  }

  private static void appendVisible(final StringBuilder result, final int codePoint) {
    final String placeholder = PLACEHOLDERS.get(codePoint);
    if (placeholder != null) {
      result.append(placeholder);
    } else if (codePoint >= 0xE000 && codePoint <= 0xF8FF) {
      result.append(PRIVATE_USE_AREA);
    } else if (codePoint >= 0xF0000 && codePoint <= 0xFFFFD) {
      result.append(SUPPLEMENTARY_PRIVATE_USE_AREA_A);
    } else if (codePoint >= 0x100000 && codePoint <= 0x10FFFD) {
      result.append(SUPPLEMENTARY_PRIVATE_USE_AREA_B);
    } else {
      result.appendCodePoint(codePoint);
    }
  }
}
