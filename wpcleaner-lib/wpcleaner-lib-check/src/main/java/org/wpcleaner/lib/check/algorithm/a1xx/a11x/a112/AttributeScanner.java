package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeAreas.AttributeArea;

final class AttributeScanner {

  private static final Pattern ATTRIBUTE =
      Pattern.compile("([A-Za-z][\\w:.-]*)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'>]+)))?");
  private static final int NAME_GROUP = 1;
  private static final List<Integer> VALUE_GROUPS = List.of(2, 3, 4);

  private AttributeScanner() {}

  static List<Attribute> scan(final String text, final AttributeArea area) {
    final Matcher matcher = ATTRIBUTE.matcher(text).region(area.begin(), area.end());
    return matcher.results().map(AttributeScanner::toAttribute).toList();
  }

  private static Attribute toAttribute(final MatchResult result) {
    final int valueGroup =
        VALUE_GROUPS.stream().filter(group -> result.start(group) >= 0).findFirst().orElse(0);
    final boolean hasValue = valueGroup > 0;
    return new Attribute(
        result.start(),
        result.end(),
        result.group(NAME_GROUP).toLowerCase(Locale.ROOT),
        hasValue ? result.start(valueGroup) : result.end(),
        hasValue ? result.end(valueGroup) : result.end());
  }

  record Attribute(int begin, int end, String name, int valueBegin, int valueEnd) {

    String value(final String text) {
      return text.substring(valueBegin, valueEnd);
    }

    boolean isAlone(final String text, final AttributeArea area) {
      return IntStream.concat(
              IntStream.range(area.begin(), begin), IntStream.range(end, area.end()))
          .allMatch(index -> Character.isWhitespace(text.charAt(index)));
    }
  }
}
