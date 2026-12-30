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
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.InnermostFinder;

final class FormattingsCrossingFormattings {

  private final List<ClosedFormatting> formattings;
  private final InnermostFinder<ImageElement> images;

  FormattingsCrossingFormattings(final Page page) {
    this.formattings =
        page.analysis().getFormattings().stream().flatMap(ClosedFormatting::stream).toList();
    this.images = new InnermostFinder<>(page.analysis().getImages());
  }

  Stream<CheckError> analyze() {
    return IntStream.range(0, formattings.size()).boxed().flatMap(this::analyze);
  }

  private Stream<CheckError> analyze(final int index) {
    final ClosedFormatting formatting = formattings.get(index);
    return formattings.subList(index + 1, formattings.size()).stream()
        .takeWhile(other -> other.opening().begin() < formatting.closing().begin())
        .filter(other -> other.closing().begin() > formatting.closing().begin())
        .filter(other -> !spansImageParameters(formatting) && !spansImageParameters(other))
        .limit(1)
        .map(
            other ->
                new CheckError(
                    CheckAlgorithm539.ERROR_NUMBER,
                    other.opening().begin(),
                    formatting.closing().end(),
                    List.of()));
  }

  private boolean spansImageParameters(final ClosedFormatting formatting) {
    final int begin = formatting.opening().begin();
    return images.find(begin).stream()
        .flatMap(image -> image.parameters().stream())
        .anyMatch(
            parameter ->
                parameter.begin() <= begin
                    && begin < parameter.end()
                    && parameter.end() <= formatting.closing().begin());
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
