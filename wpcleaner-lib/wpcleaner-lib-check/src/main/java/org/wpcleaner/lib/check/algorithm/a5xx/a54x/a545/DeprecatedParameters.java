package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a545;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.Map;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;

record DeprecatedParameters(Map<PageTitle, Map<String, DeprecatedParameter>> templates) {

  DeprecatedParameters {
    templates = Map.copyOf(templates);
  }

  Map<String, DeprecatedParameter> of(final PageTitle template) {
    return templates.getOrDefault(template, Map.of());
  }
}
