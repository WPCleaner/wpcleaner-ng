package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a553;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Set;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

record SeparationRules(Set<String> suffixes, Set<String> words) {

  private static final String PARAMETER_SUFFIXES = "suffixes";
  private static final String PARAMETER_WORDS = "words";

  SeparationRules {
    suffixes = Set.copyOf(suffixes);
    words = Set.copyOf(words);
  }

  static SeparationRules of(final CheckAlgorithmConfiguration configuration) {
    return new SeparationRules(
        Set.copyOf(configuration.getStrings(PARAMETER_SUFFIXES)),
        Set.copyOf(configuration.getStrings(PARAMETER_WORDS)));
  }
}
