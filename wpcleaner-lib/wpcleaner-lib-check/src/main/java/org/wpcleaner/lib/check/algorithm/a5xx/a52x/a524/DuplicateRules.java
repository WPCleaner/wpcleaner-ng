package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a524;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.template.TemplateElement;

record DuplicateRules(List<ValueRule> identical, List<ValueRule> ignored) {

  DuplicateRules {
    identical = List.copyOf(identical);
    ignored = List.copyOf(ignored);
  }

  boolean areIdentical(
      final TemplateElement template,
      final String parameterName,
      final String value,
      final String otherValue) {
    return identical.stream()
        .filter(rule -> rule.appliesTo(template, parameterName))
        .anyMatch(rule -> rule.values().contains(value) && rule.values().contains(otherValue));
  }

  boolean isIgnored(
      final TemplateElement template, final String parameterName, final String value) {
    return ignored.stream()
        .filter(rule -> rule.appliesTo(template, parameterName))
        .anyMatch(rule -> rule.values().contains(value));
  }
}
