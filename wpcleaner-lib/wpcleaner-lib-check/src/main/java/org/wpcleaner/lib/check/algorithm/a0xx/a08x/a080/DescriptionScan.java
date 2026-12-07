package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a080;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

record DescriptionScan(int stop, int firstNewLine, boolean closed, boolean bounded) {
  boolean hasLineBreak() {
    return firstNewLine >= 0;
  }
}
