package org.wpcleaner.lib.check.algorithm.sortkey;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public final class SortKeyBuilder {

  private static final String SPACE = " ";

  private String sortKey = "";
  private boolean afterWord;

  public SortKeyBuilder append(final CharSequence text) {
    if (!afterWord) {
      sortKey = sortKey.concat(text.toString());
      return this;
    }
    final String content = text.toString().stripLeading();
    if (!content.isEmpty()) {
      sortKey = String.join(SPACE, sortKey, content);
      afterWord = false;
    }
    return this;
  }

  public SortKeyBuilder append(final CharacterReplacement replacement) {
    if (!replacement.word()) {
      return append(replacement.text());
    }
    final String text = sortKey.stripTrailing();
    final String word = replacement.text().trim();
    sortKey = text.isEmpty() ? word : String.join(SPACE, text, word);
    afterWord = true;
    return this;
  }

  @Override
  public String toString() {
    return sortKey;
  }
}
