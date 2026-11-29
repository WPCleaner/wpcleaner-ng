package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.wpcleaner.api.analysis.title.TitleElement;

record TableOfContents(List<TitleElement> titles, List<Integer> levels) {

  private static final int MIN_LEVEL = 1;
  private static final int MAX_LEVEL = 6;

  TableOfContents {
    titles = List.copyOf(titles);
    levels = List.copyOf(levels);
  }

  static TableOfContents of(final List<TitleElement> titles) {
    return new TableOfContents(titles, titles.stream().map(TitleElement::level).toList());
  }

  int getLevel(final TitleElement title) {
    return levels.get(titles.indexOf(title));
  }

  TableOfContents update(final List<TitleElement> newTitles) {
    final boolean sameTitles =
        newTitles.size() == titles.size()
            && IntStream.range(0, titles.size())
                .allMatch(index -> isSameTitle(titles.get(index), newTitles.get(index)));
    return sameTitles ? new TableOfContents(newTitles, levels) : of(newTitles);
  }

  private static boolean isSameTitle(final TitleElement title, final TitleElement newTitle) {
    return title.level() == newTitle.level() && title.title().equals(newTitle.title());
  }

  TableOfContents changeLevel(final List<TitleElement> selectedTitles, final int levelChange) {
    final List<Integer> newLevels = new ArrayList<>(levels);
    int subtreeEnd = 0;
    for (int index = 0; index < titles.size(); index++) {
      if (index >= subtreeEnd && selectedTitles.contains(titles.get(index))) {
        subtreeEnd = findSubtreeEnd(index);
        changeLevel(newLevels, index, subtreeEnd, levelChange);
      }
    }
    return new TableOfContents(titles, newLevels);
  }

  private int findSubtreeEnd(final int titleIndex) {
    final int level = titles.get(titleIndex).level();
    int index = titleIndex + 1;
    while (index < titles.size() && titles.get(index).level() > level) {
      index++;
    }
    return index;
  }

  private static void changeLevel(
      final List<Integer> newLevels, final int begin, final int end, final int levelChange) {
    final boolean validLevels =
        IntStream.range(begin, end)
            .map(index -> newLevels.get(index) + levelChange)
            .allMatch(level -> level >= MIN_LEVEL && level <= MAX_LEVEL);
    if (validLevels) {
      IntStream.range(begin, end)
          .forEach(index -> newLevels.set(index, newLevels.get(index) + levelChange));
    }
  }

  List<TitleElement> getChangedTitles() {
    return IntStream.range(0, titles.size())
        .filter(index -> titles.get(index).level() != levels.get(index))
        .mapToObj(
            index -> {
              final TitleElement title = titles.get(index);
              return new TitleElement(title.begin(), title.end(), levels.get(index), title.title());
            })
        .toList();
  }
}
