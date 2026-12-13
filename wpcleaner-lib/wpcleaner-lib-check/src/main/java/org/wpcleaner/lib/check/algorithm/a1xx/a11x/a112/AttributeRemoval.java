package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeAreas.AttributeArea;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeScanner.Attribute;

final class AttributeRemoval {

  private AttributeRemoval() {}

  static CheckError remove(
      final String text,
      final AttributeArea area,
      final Attribute attribute,
      final boolean automatic) {
    if (area.removalEnd() > area.end() && attribute.isAlone(text, area)) {
      return removal(area.begin(), area.removalEnd(), automatic);
    }
    int begin = attribute.begin();
    while (begin > area.begin() && Character.isWhitespace(text.charAt(begin - 1))) {
      begin--;
    }
    return removal(begin, attribute.end(), automatic);
  }

  static CheckError removal(final int begin, final int end, final boolean automatic) {
    return new CheckError(
        CheckAlgorithm112.ALGORITHM_NUMBER, begin, end, List.of(new Replacement("", automatic)));
  }
}
