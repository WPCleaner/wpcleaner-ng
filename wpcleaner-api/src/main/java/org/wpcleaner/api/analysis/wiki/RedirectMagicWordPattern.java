package org.wpcleaner.api.analysis.wiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.wpcleaner.api.analysis.preprocessor.MagicWordIndex;

public final class RedirectMagicWordPattern {

  private static final String REDIRECT_MAGIC_WORD = "redirect";

  private RedirectMagicWordPattern() {}

  public static Optional<Pattern> of(final MagicWordIndex magicWordIndex) {
    return magicWordIndex
        .findByName(REDIRECT_MAGIC_WORD)
        .filter(magicWord -> !magicWord.aliases().isEmpty())
        .map(
            magicWord ->
                Pattern.compile(
                    magicWord.aliases().stream()
                        .sorted(Comparator.comparingInt(String::length).reversed())
                        .map(Pattern::quote)
                        .collect(Collectors.joining("|")),
                    magicWord.caseSensitive()
                        ? 0
                        : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
  }
}
