package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a514;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Objects;
import org.wpcleaner.lib.check.algorithm.reference.Reference;

record ReferenceName(String group, String name) {

  static ReferenceName of(final Reference reference) {
    return new ReferenceName(reference.group(), Objects.requireNonNull(reference.name()));
  }
}
