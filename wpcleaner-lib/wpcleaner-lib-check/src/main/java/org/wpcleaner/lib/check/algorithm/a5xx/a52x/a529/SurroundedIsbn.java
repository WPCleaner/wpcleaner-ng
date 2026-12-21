package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a529;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;

record SurroundedIsbn(MagicLinkElement isbn, String prefix, String suffix) {

  private static final List<String> BEFORE_ISBN = List.of("<small>", "(");
  private static final List<String> AFTER_ISBN = List.of("</small>", ")");

  static SurroundedIsbn of(final String text, final MagicLinkElement isbn) {
    int begin = isbn.begin();
    boolean extended = true;
    while (extended) {
      extended = false;
      for (final String before : BEFORE_ISBN) {
        if (begin >= before.length() && text.startsWith(before, begin - before.length())) {
          begin -= before.length();
          extended = true;
        }
      }
    }
    int end = isbn.end();
    extended = true;
    while (extended) {
      extended = false;
      for (final String after : AFTER_ISBN) {
        if (text.startsWith(after, end)) {
          end += after.length();
          extended = true;
        }
      }
    }
    return new SurroundedIsbn(
        isbn, text.substring(begin, isbn.begin()), text.substring(isbn.end(), end));
  }

  int begin() {
    return isbn.begin() - prefix.length();
  }

  int end() {
    return isbn.end() + suffix.length();
  }

  boolean hasSurroundings() {
    return !prefix.isEmpty() || !suffix.isEmpty();
  }

  String surround(final String replacement) {
    return prefix + replacement + suffix;
  }
}
