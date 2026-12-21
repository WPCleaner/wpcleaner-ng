package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

final class ImageParameterRanges {

  private static final String PARAMETER_SEPARATOR = "|";

  private ImageParameterRanges() {}

  static int separatorBegin(final ImageParameter parameter) {
    return parameter.begin() - PARAMETER_SEPARATOR.length();
  }

  static String withSeparator(final String text, final ImageParameter parameter) {
    return text.substring(separatorBegin(parameter), parameter.end());
  }

  static CheckError error(
      final int algorithm, final ImageParameter parameter, final List<Replacement> replacements) {
    return new CheckError(algorithm, separatorBegin(parameter), parameter.end(), replacements);
  }

  static Replacement removal(final boolean automatic) {
    return new Replacement("", automatic);
  }

  static Replacement replacementOption(final String option, final boolean automatic) {
    return new Replacement(PARAMETER_SEPARATOR + option, automatic);
  }
}
