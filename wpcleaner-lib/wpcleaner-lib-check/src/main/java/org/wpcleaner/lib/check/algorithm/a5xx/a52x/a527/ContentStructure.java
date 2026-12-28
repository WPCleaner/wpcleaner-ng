package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a527;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.template.TemplateElement;

record ContentStructure(List<String> texts, List<TemplateCall> templateCalls) {

  ContentStructure {
    texts = List.copyOf(texts);
    templateCalls = List.copyOf(templateCalls);
  }

  static ContentStructure of(
      final DefinedReference reference, final List<TemplateElement> templates) {
    final String text = reference.text();
    final List<String> texts = new ArrayList<>();
    final List<TemplateCall> templateCalls = new ArrayList<>();
    int textBegin = reference.contentBegin();
    for (final TemplateElement template : findTemplatesInContent(reference, templates)) {
      final Optional<TemplateCall> templateCall = TemplateCall.of(template);
      if (template.begin() >= textBegin && templateCall.isPresent()) {
        texts.add(text.substring(textBegin, template.begin()));
        templateCalls.add(templateCall.get());
        textBegin = template.end();
      }
    }
    texts.add(text.substring(textBegin, reference.contentEnd()));
    texts.set(0, texts.getFirst().stripLeading());
    texts.set(texts.size() - 1, texts.getLast().stripTrailing());
    return new ContentStructure(texts, templateCalls);
  }

  private static List<TemplateElement> findTemplatesInContent(
      final DefinedReference reference, final List<TemplateElement> templates) {
    return templates.stream()
        .filter(template -> template.begin() >= reference.contentBegin())
        .filter(template -> template.end() <= reference.contentEnd())
        .sorted(Comparator.comparingInt(TemplateElement::begin))
        .toList();
  }
}
