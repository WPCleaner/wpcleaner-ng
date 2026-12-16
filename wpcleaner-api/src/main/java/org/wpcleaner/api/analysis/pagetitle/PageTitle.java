package org.wpcleaner.api.analysis.pagetitle;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.repository.namespace.CommonNamespaces;

public record PageTitle(int namespace, String text) {

  public boolean isInMainNamespace() {
    return namespace == CommonNamespaces.MAIN.id;
  }
}
