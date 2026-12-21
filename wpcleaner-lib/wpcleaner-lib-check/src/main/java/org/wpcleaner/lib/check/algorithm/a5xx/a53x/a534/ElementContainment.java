package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;

final class ElementContainment {

  private final PageAnalysis analysis;

  ElementContainment(final PageAnalysis analysis) {
    this.analysis = analysis;
  }

  boolean isInFunctionOrParameter(final int index) {
    return analysis.getFunctions().stream().anyMatch(function -> contains(function, index))
        || analysis.getParameters().stream().anyMatch(parameter -> contains(parameter, index));
  }

  boolean isInTemplateOrParameterStartingAfter(final int index, final int limit) {
    return analysis.getTemplates().stream()
            .anyMatch(template -> template.begin() > limit && contains(template, index))
        || analysis.getParameters().stream()
            .anyMatch(parameter -> parameter.begin() > limit && contains(parameter, index));
  }

  private static boolean contains(final Element element, final int index) {
    return element.begin() <= index && index < element.end();
  }
}
