package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a552;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.function.FunctionElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;

record Transclusion(
    int begin, int end, String name, Optional<PageTitle> title, OptionalInt argumentsBegin) {

  static Transclusion of(final TemplateElement template) {
    return new Transclusion(
        template.begin(),
        template.end(),
        template.name(),
        Optional.of(template.title()),
        findArgumentsBegin(template.parameters()));
  }

  static Transclusion of(final PageAnalysis analysis, final FunctionElement function) {
    return new Transclusion(
        function.begin(),
        function.end(),
        function.name(),
        analysis.normalizeTemplateTitle(function.name()),
        findArgumentsBegin(function.parameters()));
  }

  private static OptionalInt findArgumentsBegin(final List<TemplateParameter> parameters) {
    return parameters.stream().mapToInt(TemplateParameter::begin).findFirst();
  }
}
