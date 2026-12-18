package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a524;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Set;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;

record ValueRule(PageTitle template, String parameter, Set<String> values) {

  ValueRule {
    values = Set.copyOf(values);
  }

  boolean appliesTo(final TemplateElement templateElement, final String parameterName) {
    return template.equals(templateElement.title()) && parameter.equals(parameterName);
  }
}
