package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public enum IdentifierTemplateKind {
  IDENTIFIER_TEMPLATE,
  HELP_NEEDED_TEMPLATE,
  IDENTIFIER_PARAMETER;

  public boolean isHelpRequested() {
    return this == HELP_NEEDED_TEMPLATE;
  }
}
