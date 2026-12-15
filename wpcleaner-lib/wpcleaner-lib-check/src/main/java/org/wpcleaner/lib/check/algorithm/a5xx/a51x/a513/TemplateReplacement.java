package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

record TemplateReplacement(
    String template,
    Optional<String> replacement,
    boolean fullReplacement,
    boolean automatic,
    boolean extraction) {

  static final String FIELD_REPLACEMENT = "replacement";
  static final String FIELD_AUTOMATIC = "automatic";
  static final String FIELD_EXTRACTION = "extraction";
  static final String FIELD_FULL_REPLACEMENT = "full_replacement";
  private static final String TEMPLATE_START = "{{";
  private static final String TEMPLATE_END = "}}";
  private static final int TEMPLATE_END_LENGTH = TEMPLATE_END.length();

  static TemplateReplacement of(final TemplateDefinition definition) {
    final String name = definition.template();
    final boolean bracedName =
        name.length() > TEMPLATE_START.length() + TEMPLATE_END.length()
            && name.startsWith(TEMPLATE_START)
            && name.endsWith(TEMPLATE_END);
    return new TemplateReplacement(
        bracedName
            ? name.substring(TEMPLATE_START.length(), name.length() - TEMPLATE_END.length())
            : name,
        definition.parameter(FIELD_REPLACEMENT),
        bracedName || isTrue(definition, FIELD_FULL_REPLACEMENT),
        isTrue(definition, FIELD_AUTOMATIC),
        isTrue(definition, FIELD_EXTRACTION));
  }

  Optional<String> replaceFrom(
      final String text, final TemplateElement templateElement, final int end) {
    return replacement.map(
        value ->
            fullReplacement
                ? value + text.substring(templateElement.end(), end)
                : TEMPLATE_START + value + text.substring(nameEnd(templateElement), end));
  }

  private static int nameEnd(final TemplateElement templateElement) {
    return templateElement.parameters().isEmpty()
        ? templateElement.end() - TEMPLATE_END_LENGTH
        : templateElement.parameters().getFirst().begin() - 1;
  }

  private static boolean isTrue(final TemplateDefinition definition, final String field) {
    return definition.parameter(field).map(Boolean::parseBoolean).orElse(false);
  }
}
