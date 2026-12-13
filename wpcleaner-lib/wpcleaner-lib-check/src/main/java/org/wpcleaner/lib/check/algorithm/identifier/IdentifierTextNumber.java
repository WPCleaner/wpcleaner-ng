package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public record IdentifierTextNumber(int numberBegin, int numberEnd, int end, boolean correct) {

  public boolean isEmpty() {
    return numberBegin < 0;
  }

  @FunctionalInterface
  public interface Scanner {

    IdentifierTextNumber scan(String text, int begin, boolean correctBefore);
  }
}
