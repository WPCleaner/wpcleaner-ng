package org.wpcleaner.lib.check.algorithm.a0xx.a01x.a016;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

final class EnabledControlCharacters {

  private static final String PARAMETER_USE_PREFIX = "use_";

  private final CheckAlgorithmConfiguration configuration;
  private final Map<Integer, Boolean> enabledByCodePoint = new ConcurrentHashMap<>();

  EnabledControlCharacters(final CheckAlgorithmConfiguration configuration) {
    this.configuration = configuration;
  }

  Optional<ControlCharacter> find(final int codePoint) {
    return ControlCharacter.of(codePoint)
        .filter(_ -> enabledByCodePoint.computeIfAbsent(codePoint, this::isEnabled));
  }

  private boolean isEnabled(final int codePoint) {
    return configuration.getBoolean(
        PARAMETER_USE_PREFIX + Integer.toHexString(codePoint).toUpperCase(Locale.ROOT), true);
  }
}
