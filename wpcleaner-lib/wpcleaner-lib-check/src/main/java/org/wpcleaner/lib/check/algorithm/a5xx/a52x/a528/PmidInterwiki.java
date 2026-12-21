package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a528;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;

record PmidInterwiki(String code) {

  private static final String PREFIX = "PMID";

  static List<PmidInterwiki> of(final WPCleanerConfiguration configuration) {
    return configuration.getLines(WPCleanerParameter.PMID_INTERWIKIS).stream()
        .map(ConfigurationParser::splitLine)
        .filter(fields -> !fields.isEmpty() && !fields.getFirst().isBlank())
        .map(fields -> new PmidInterwiki(fields.getFirst()))
        .toList();
  }

  String build(final String number) {
    return "[[:" + code + ":" + number + "|" + PREFIX + " " + number + "]]";
  }
}
