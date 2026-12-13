package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;

public record TextExclusions(List<Area> areas) {

  private static final PageAnalysisCacheKey<TextExclusions> CACHED_EXCLUSIONS =
      new PageAnalysisCacheKey<>(TextExclusions::findExclusions);

  public TextExclusions {
    areas = mergeOverlappingAreas(areas);
  }

  public static TextExclusions of(final PageAnalysis analysis) {
    return analysis.getCached(CACHED_EXCLUSIONS);
  }

  private static TextExclusions findExclusions(final PageAnalysis analysis) {
    return new TextExclusions(
        Stream.concat(
                analysis.getComments().stream()
                    .map(comment -> new Area(comment.begin(), comment.end())),
                analysis.getCompleteTags().stream()
                    .filter(TextExclusions::hasNonWikiContent)
                    .map(Area::inside))
            .toList());
  }

  public boolean contains(final int index) {
    int low = 0;
    int high = areas.size() - 1;
    while (low <= high) {
      final int middle = (low + high) >>> 1;
      final Area area = areas.get(middle);
      if (index < area.begin()) {
        high = middle - 1;
      } else if (index >= area.end()) {
        low = middle + 1;
      } else {
        return true;
      }
    }
    return false;
  }

  private static List<Area> mergeOverlappingAreas(final List<Area> areas) {
    final List<Area> merged = new ArrayList<>();
    areas.stream()
        .filter(area -> area.begin() < area.end())
        .sorted(Comparator.comparingInt(Area::begin))
        .forEach(
            area -> {
              final int lastIndex = merged.size() - 1;
              if (lastIndex >= 0 && area.begin() <= merged.get(lastIndex).end()) {
                final Area last = merged.get(lastIndex);
                merged.set(lastIndex, new Area(last.begin(), Math.max(last.end(), area.end())));
              } else {
                merged.add(area);
              }
            });
    return List.copyOf(merged);
  }

  private static boolean hasNonWikiContent(final CompleteTagElement tag) {
    return tag.startTag().type().filter(type -> !type.hasWikiContent()).isPresent();
  }

  public record Area(int begin, int end) {

    public static Area inside(final CompleteTagElement tag) {
      final int begin = tag.startTag().end();
      final int end = tag.endTag().begin();
      return new Area(begin, end);
    }
  }
}
