package org.wpcleaner.api.analysis.preprocessor;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.TextBrowser;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.repository.magicword.MagicWord;

final class TitleElementFactory {

  private static final String TRAILING_WHITESPACE = " \t";
  private static final int MIN_SINGLE_RUN_COUNT = 3;
  private static final int MAX_LEVEL = 6;
  private static final String BEHAVIOR_SWITCH_PREFIX = "__";
  private static final String TOC_MAGIC_WORD = "toc";

  private final String text;
  private final List<MagicWord> behaviorSwitchMagicWords;
  private final List<TitleCandidate> titles;

  TitleElementFactory(final String text, final List<MagicWord> magicWords) {
    this.text = text;
    this.behaviorSwitchMagicWords =
        magicWords.stream().filter(MagicWord::doubleUnderscore).toList();
    this.titles = new ArrayList<>();
  }

  List<TitleElement> getTitles(final List<Element> exclusions) {
    final OptionalInt firstToc =
        titles.stream().anyMatch(title -> !title.trailingTocBegins().isEmpty())
            ? findFirstToc(exclusions)
            : OptionalInt.empty();
    return titles.stream()
        .filter(
            title -> firstToc.isEmpty() || !title.trailingTocBegins().contains(firstToc.getAsInt()))
        .map(TitleCandidate::title)
        .sorted(Element.COMPARATOR)
        .toList();
  }

  void persist(final TitleLine titleLine, final List<CommentElement> comments) {
    final List<Integer> trailingTocBegins = new ArrayList<>();
    final int titleEnd = findTitleEnd(titleLine, comments, trailingTocBegins);
    final int equalsCount = countEqualsBefore(titleLine.begin(), titleEnd);
    if (equalsCount == 0) {
      return;
    }
    final int level =
        titleEnd - equalsCount == titleLine.begin()
            ? computeSingleRunLevel(equalsCount)
            : Math.min(equalsCount, titleLine.count());
    if (level == 0) {
      return;
    }
    titles.add(
        new TitleCandidate(
            new TitleElement(
                titleLine.begin(),
                titleEnd,
                level,
                text.substring(titleLine.begin() + level, titleEnd - level).trim()),
            List.copyOf(trailingTocBegins)));
  }

  private int findTitleEnd(
      final TitleLine titleLine,
      final List<CommentElement> comments,
      final List<Integer> trailingTocBegins) {
    int titleEnd = skipWhitespaceBefore(titleLine.begin(), titleLine.end());
    boolean elementFound = true;
    while (elementFound) {
      elementFound = false;
      for (final CommentElement comment : comments) {
        if (comment.end() == titleEnd && comment.begin() > titleLine.begin()) {
          titleEnd = skipWhitespaceBefore(titleLine.begin(), comment.begin());
          elementFound = true;
        }
      }
      final Optional<BehaviorSwitch> behaviorSwitch = findBehaviorSwitchEndingAt(titleEnd);
      if (behaviorSwitch.isPresent()) {
        if (TOC_MAGIC_WORD.equals(behaviorSwitch.get().magicWord().name())) {
          trailingTocBegins.add(behaviorSwitch.get().begin());
        }
        titleEnd = skipWhitespaceBefore(titleLine.begin(), behaviorSwitch.get().begin());
        elementFound = true;
      }
    }
    return titleEnd;
  }

  private Optional<BehaviorSwitch> findBehaviorSwitchEndingAt(final int end) {
    return behaviorSwitchMagicWords.stream()
        .flatMap(
            magicWord ->
                magicWord.aliases().stream()
                    .filter(
                        alias ->
                            text.regionMatches(
                                !magicWord.caseSensitive(),
                                end - alias.length(),
                                alias,
                                0,
                                alias.length()))
                    .map(alias -> new BehaviorSwitch(end - alias.length(), magicWord)))
        .findFirst();
  }

  private OptionalInt findFirstToc(final List<Element> exclusions) {
    final TextBrowser textBrowser = new TextBrowser(text);
    textBrowser.addExclusions(exclusions);
    final List<MagicWord> tocMagicWords =
        behaviorSwitchMagicWords.stream()
            .filter(magicWord -> TOC_MAGIC_WORD.equals(magicWord.name()))
            .toList();
    int index = text.indexOf(BEHAVIOR_SWITCH_PREFIX);
    while (index >= 0) {
      if (isTocAt(index, tocMagicWords, textBrowser)) {
        return OptionalInt.of(index);
      }
      index = text.indexOf(BEHAVIOR_SWITCH_PREFIX, index + 1);
    }
    return OptionalInt.empty();
  }

  private boolean isTocAt(
      final int index, final List<MagicWord> tocMagicWords, final TextBrowser textBrowser) {
    return tocMagicWords.stream()
        .anyMatch(
            magicWord ->
                magicWord.aliases().stream()
                    .anyMatch(
                        alias ->
                            text.regionMatches(
                                    !magicWord.caseSensitive(), index, alias, 0, alias.length())
                                && textBrowser.isContinuous(index, alias.length())));
  }

  private int skipWhitespaceBefore(final int begin, final int end) {
    int index = end;
    while (index > begin && TRAILING_WHITESPACE.indexOf(text.charAt(index - 1)) >= 0) {
      index--;
    }
    return index;
  }

  private int countEqualsBefore(final int begin, final int end) {
    int count = 0;
    while (end - count > begin && text.charAt(end - count - 1) == BracketStack.EQUAL) {
      count++;
    }
    return count;
  }

  private static int computeSingleRunLevel(final int equalsCount) {
    if (equalsCount < MIN_SINGLE_RUN_COUNT) {
      return 0;
    }
    return Math.min(MAX_LEVEL, (equalsCount - 1) / 2);
  }

  private record TitleCandidate(TitleElement title, List<Integer> trailingTocBegins) {}

  private record BehaviorSwitch(int begin, MagicWord magicWord) {}
}
