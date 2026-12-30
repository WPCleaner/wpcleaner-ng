package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingMarkup;
import org.wpcleaner.lib.check.CheckError;

final class FormattingsCrossingFormattings {

  private final List<ClosedFormatting> formattings;

  FormattingsCrossingFormattings(final Page page) {
    this.formattings =
        page.analysis().getFormattings().stream().flatMap(ClosedFormatting::stream).toList();
  }

  Stream<CheckError> analyze() {
    return IntStream.range(0, formattings.size()).boxed().flatMap(this::analyze);
  }

  private Stream<CheckError> analyze(final int index) {
    final ClosedFormatting formatting = formattings.get(index);
    return formattings.subList(index + 1, formattings.size()).stream()
        .takeWhile(other -> other.opening().begin() < formatting.closing().begin())
        .filter(other -> other.closing().begin() > formatting.closing().begin())
        .limit(1)
        .map(
            other ->
                new CheckError(
                    CheckAlgorithm539.ERROR_NUMBER,
                    other.opening().begin(),
                    formatting.closing().end(),
                    List.of()));
  }

  private record ClosedFormatting(FormattingMarkup opening, FormattingMarkup closing) {

    private static Stream<ClosedFormatting> stream(final FormattingElement formatting) {
      final FormattingMarkup closing = formatting.closing();
      return closing == null
          ? Stream.empty()
          : Stream.of(new ClosedFormatting(formatting.opening(), closing));
    }
  }
}
