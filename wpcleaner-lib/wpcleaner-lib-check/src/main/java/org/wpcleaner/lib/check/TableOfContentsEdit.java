package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.utils.GT;

public record TableOfContentsEdit(String label) implements Suggestion {

  public TableOfContentsEdit() {
    this(GT._T("Edit table of contents"));
  }
}
