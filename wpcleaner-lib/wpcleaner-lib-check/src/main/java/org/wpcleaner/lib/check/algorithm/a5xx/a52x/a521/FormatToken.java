package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a521;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.OptionalInt;
import org.wpcleaner.api.analysis.Element;

sealed interface FormatToken {

  OptionalInt match(PageDates page, int begin, int end);

  record Literal(String text) implements FormatToken {
    @Override
    public OptionalInt match(final PageDates page, final int begin, final int end) {
      return begin + text.length() <= end && page.text().startsWith(text, begin)
          ? OptionalInt.of(begin + text.length())
          : OptionalInt.empty();
    }
  }

  record Template(String name) implements FormatToken {
    @Override
    public OptionalInt match(final PageDates page, final int begin, final int end) {
      return page.templateAt(begin, name)
          .map(Element::end)
          .map(OptionalInt::of)
          .orElseGet(OptionalInt::empty);
    }
  }

  record Field(DateField field, int length) implements FormatToken {
    @Override
    public OptionalInt match(final PageDates page, final int begin, final int end) {
      final String text = page.text();
      int digitsEnd = begin;
      while (digitsEnd < end && Character.isDigit(text.charAt(digitsEnd))) {
        digitsEnd++;
      }
      if (digitsEnd == begin) {
        return field.isWrittenAsName(length)
            ? page.monthAt(begin, end)
                .map(month -> OptionalInt.of(begin + month.length()))
                .orElseGet(OptionalInt::empty)
            : OptionalInt.empty();
      }
      return field.accepts(length, text.substring(begin, digitsEnd))
          ? OptionalInt.of(digitsEnd)
          : OptionalInt.empty();
    }
  }
}
