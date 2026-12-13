package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.IntStream;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeAreas.AttributeArea;

final class AttributeRemoval {

  private AttributeRemoval() {}

  static CheckError remove(
      final String text,
      final AttributeArea area,
      final TagAttribute attribute,
      final boolean automatic) {
    if (area.removalEnd() > area.end() && isAlone(text, area, attribute)) {
      return removal(area.begin(), area.removalEnd(), automatic);
    }
    int begin = attribute.begin();
    while (begin > area.begin() && Character.isWhitespace(text.charAt(begin - 1))) {
      begin--;
    }
    return removal(begin, attribute.end(), automatic);
  }

  private static boolean isAlone(
      final String text, final AttributeArea area, final TagAttribute attribute) {
    return IntStream.concat(
            IntStream.range(area.begin(), attribute.begin()),
            IntStream.range(attribute.end(), area.end()))
        .allMatch(index -> Character.isWhitespace(text.charAt(index)));
  }

  static CheckError removal(final int begin, final int end, final boolean automatic) {
    return new CheckError(
        CheckAlgorithm112.ALGORITHM_NUMBER, begin, end, List.of(new Replacement("", automatic)));
  }
}
