package org.wpcleaner.lib.check.algorithm.reference;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Objects;

public record ReferenceName(String group, String name) {

  public static ReferenceName of(final Reference reference) {
    return new ReferenceName(reference.group(), Objects.requireNonNull(reference.name()));
  }
}
