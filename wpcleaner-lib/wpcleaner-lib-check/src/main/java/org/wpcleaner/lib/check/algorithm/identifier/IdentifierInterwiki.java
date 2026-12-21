package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;

public record IdentifierInterwiki(String code, String prefix) {

  public static List<IdentifierInterwiki> of(
      final WPCleanerConfiguration configuration,
      final WPCleanerParameter interwikis,
      final String prefix) {
    return configuration.getLines(interwikis).stream()
        .map(ConfigurationParser::splitLine)
        .filter(fields -> !fields.isEmpty() && !fields.getFirst().isBlank())
        .map(fields -> new IdentifierInterwiki(fields.getFirst(), prefix))
        .toList();
  }

  public String build(final String number) {
    return "[[:" + code + ":" + number + "|" + prefix + " " + number + "]]";
  }
}
