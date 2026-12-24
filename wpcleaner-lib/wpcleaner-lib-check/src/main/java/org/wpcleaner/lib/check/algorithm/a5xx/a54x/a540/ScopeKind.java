package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

enum ScopeKind {
  LINE(Closing.NEVER, true),
  LIST_ITEM(Closing.CLEAN_TEXT, true),
  TAG(Closing.CLEAN_TEXT, false),
  TITLE(Closing.ALWAYS, true),
  TABLE_CAPTION(Closing.ALWAYS, true),
  TABLE_CELL(Closing.ALWAYS, true),
  LINK_TEXT(Closing.ALWAYS, false),
  IMAGE_CAPTION(Closing.ALWAYS, true),
  NAMED_PARAMETER(Closing.ALWAYS, true),
  UNNAMED_PARAMETER(Closing.NEVER, false);

  enum Closing {
    ALWAYS,
    CLEAN_TEXT,
    NEVER
  }

  private final Closing closingRule;
  private final boolean removableWhenEmpty;

  ScopeKind(final Closing closing, final boolean emptiable) {
    this.closingRule = closing;
    this.removableWhenEmpty = emptiable;
  }

  Closing closing() {
    return closingRule;
  }

  boolean emptiable() {
    return removableWhenEmpty;
  }
}
