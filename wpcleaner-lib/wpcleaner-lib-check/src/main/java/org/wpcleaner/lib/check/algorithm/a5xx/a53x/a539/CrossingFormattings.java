package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingMarkup;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.lib.check.CheckError;

final class CrossingFormattings {

  private static final Set<HtmlTagType> BLOCK_TAGS =
      Set.of(HtmlTagType.BLOCKQUOTE, HtmlTagType.CENTER, HtmlTagType.DIV, HtmlTagType.P);

  private final Page page;
  private final List<Area> areas;
  private final int[] greatestEndUpTo;

  CrossingFormattings(final Page page) {
    this.page = page;
    this.areas =
        Stream.concat(
                page.tags().stream().map(CrossingFormattings::toArea),
                page.links().stream().map(CrossingFormattings::toArea))
            .sorted(
                Comparator.comparingInt(Area::begin)
                    .thenComparing(Comparator.comparingInt(Area::end).reversed()))
            .toList();
    this.greatestEndUpTo = computeGreatestEndUpTo(areas);
  }

  Optional<CheckError> analyze(final FormattingElement formatting) {
    final FormattingMarkup closing = formatting.closing();
    if (closing == null) {
      return Optional.empty();
    }
    final FormattingMarkup opening = formatting.opening();
    return areas.subList(firstAreaEndingAtOrAfter(opening.end()), areas.size()).stream()
        .takeWhile(area -> area.begin() <= closing.begin())
        .filter(area -> area.contains(opening) != area.contains(closing))
        .findFirst()
        .map(
            area ->
                area.contains(opening)
                    ? new Crossing(area, opening, closing)
                    : new Crossing(area, closing, opening))
        .map(crossing -> createError(formatting, crossing));
  }

  private int firstAreaEndingAtOrAfter(final int position) {
    int low = 0;
    int high = greatestEndUpTo.length;
    while (low < high) {
      final int middle = (low + high) >>> 1;
      if (greatestEndUpTo[middle] < position) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    return low;
  }

  private static int[] computeGreatestEndUpTo(final List<Area> areas) {
    final int[] greatestEnds = new int[areas.size()];
    int greatestEnd = Integer.MIN_VALUE;
    for (int index = 0; index < greatestEnds.length; index++) {
      greatestEnd = Math.max(greatestEnd, areas.get(index).end());
      greatestEnds[index] = greatestEnd;
    }
    return greatestEnds;
  }

  private CheckError createError(final FormattingElement formatting, final Crossing crossing) {
    final FormattingMoves moves = new FormattingMoves(page, formatting, crossing);
    return moves
        .suggest()
        .map(
            move ->
                new CheckError(
                    CheckAlgorithm539.ERROR_NUMBER,
                    move.begin(),
                    move.end(),
                    List.of(move.replacement())))
        .orElseGet(
            () ->
                new CheckError(
                    CheckAlgorithm539.ERROR_NUMBER,
                    crossing.inside().begin(),
                    crossing.inside().end(),
                    List.of()));
  }

  private static Area toArea(final CompleteTagElement tag) {
    return new Area(
        tag.begin(),
        tag.end(),
        tag.startTag().end(),
        tag.endTag().begin(),
        BLOCK_TAGS.stream().anyMatch(tag::is));
  }

  private static Area toArea(final Link link) {
    return new Area(link.begin(), link.end(), link.textBegin(), link.textEnd(), false);
  }
}
