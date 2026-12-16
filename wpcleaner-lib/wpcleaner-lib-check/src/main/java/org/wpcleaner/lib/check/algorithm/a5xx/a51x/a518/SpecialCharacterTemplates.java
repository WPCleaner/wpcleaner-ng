package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a518;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

record SpecialCharacterTemplates(Map<Character, String> templateNames) {

  private static final String PARAMETER_APOSTROPHE_TEMPLATE = "apostrophe_template";
  private static final String PARAMETER_ASTERISK_TEMPLATE = "asterisk_template";
  private static final String PARAMETER_OPEN_SB_TEMPLATE = "open_sb_template";
  private static final String PARAMETER_CLOSE_SB_TEMPLATE = "close_sb_template";

  SpecialCharacterTemplates {
    templateNames = Map.copyOf(templateNames);
  }

  static SpecialCharacterTemplates of(final CheckAlgorithmConfiguration configuration) {
    final Map<Character, String> names = new HashMap<>();
    register(names, '\'', configuration.getString(PARAMETER_APOSTROPHE_TEMPLATE));
    register(names, '*', configuration.getString(PARAMETER_ASTERISK_TEMPLATE));
    register(names, '[', configuration.getString(PARAMETER_OPEN_SB_TEMPLATE));
    register(names, ']', configuration.getString(PARAMETER_CLOSE_SB_TEMPLATE));
    return new SpecialCharacterTemplates(names);
  }

  String replaceCharacters(final String text) {
    final StringBuilder replaced = new StringBuilder();
    text.chars()
        .forEach(
            character -> {
              final String templateName = templateNames.get((char) character);
              if (templateName == null) {
                replaced.append((char) character);
              } else {
                replaced.append(TemplateBuilder.from(templateName).build());
              }
            });
    return replaced.toString();
  }

  private static void register(
      final Map<Character, String> names, final char character, final Optional<String> name) {
    name.map(String::trim)
        .filter(trimmed -> !trimmed.isEmpty())
        .ifPresent(trimmed -> names.put(character, trimmed));
  }
}
