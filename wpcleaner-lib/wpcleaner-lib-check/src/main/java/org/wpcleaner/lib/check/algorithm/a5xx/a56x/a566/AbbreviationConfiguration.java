package org.wpcleaner.lib.check.algorithm.a5xx.a56x.a566;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;

record AbbreviationConfiguration(
    ReplacementConfiguration replacements,
    List<TemplateConfiguration> templates,
    List<String> categories) {

  AbbreviationConfiguration {
    templates = List.copyOf(templates);
    categories = List.copyOf(categories);
  }
}
