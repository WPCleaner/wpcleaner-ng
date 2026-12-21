package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532.AreaReducer.Range;

final class AreaAnalyzer {

  private static final String ELLIPSIS = "...";
  private static final char APOSTROPHE = '\'';

  private final PageAnalysis analysis;
  private final TagPairing pairing;
  private final AreaOverlap overlap;
  private final AreaReducer reducer;
  private final String text;

  AreaAnalyzer(final PageAnalysis analysis, final TagPairing pairing, final AreaOverlap overlap) {
    this.analysis = analysis;
    this.pairing = pairing;
    this.overlap = overlap;
    this.reducer = new AreaReducer(analysis, pairing);
    this.text = analysis.getText();
  }

  Optional<CheckError> analyze(final TagArea area) {
    final TagElement tag = area.tag();
    if (tag.begin() < area.begin() || tag.end() > area.end()) {
      return Optional.empty();
    }
    final Range range = reducer.reduce(area);
    return range.end() == tag.end() ? analyzeLastTag(area, range) : analyzeInnerTag(area, range);
  }

  private Optional<CheckError> analyzeLastTag(final TagArea area, final Range range) {
    final TagElement tag = area.tag();
    final List<TagElement> previousTags = findPreviousUnpairedTags(tag, range.begin());
    if (previousTags.isEmpty()) {
      return Optional.of(createError(tag.begin(), tag.end(), suggestionsForAloneTag(area, range)));
    }
    final TagElement previous = previousTags.getFirst();
    final int betweenBegin = previous.end();
    final int betweenEnd = tag.begin();
    if (overlap.crosses(betweenBegin, betweenEnd)) {
      return Optional.empty();
    }
    final String replacement = text.substring(range.begin(), tag.begin()) + closingTag(previous);
    final String label =
        text.substring(range.begin(), previous.end()) + ELLIPSIS + closingTag(previous);
    return Optional.of(
        createError(
            range.begin(),
            tag.end(),
            List.of(
                new Replacement(
                    replacement, label, area.automatic() && previousTags.size() == 1))));
  }

  private List<TagElement> findPreviousUnpairedTags(final TagElement tag, final int begin) {
    final List<TagElement> previousTags =
        new ArrayList<>(
            pairing.tagsWithin(begin, tag.begin()).stream()
                .filter(pairing::isUnpairedStartTag)
                .filter(other -> other.normalizedName().equals(tag.normalizedName()))
                .toList());
    return previousTags.reversed();
  }

  private List<Suggestion> suggestionsForAloneTag(final TagArea area, final Range range) {
    final TagElement tag = area.tag();
    final String closed = text.substring(tag.begin(), tag.end()) + closingTag(tag);
    if (tag.begin() != range.begin()) {
      return List.of(new Replacement("", false), new Replacement(closed, false));
    }
    return switch (area.aloneAction()) {
      case DELETE -> List.of(new Replacement("", area.automatic()));
      case CLOSE -> List.of(new Replacement(closed, area.automatic()));
      case NOTHING -> List.of();
    };
  }

  private Optional<CheckError> analyzeInnerTag(final TagArea area, final Range range) {
    final TagElement tag = area.tag();
    if (hasUnpairedSameTagBefore(tag, range.begin())
        || overlap.crosses(tag.end() - 1, range.end())) {
      return Optional.empty();
    }
    return AreaContent.scanAfter(analysis, pairing, tag, range.end())
        .map(content -> createCloseError(area, range, content));
  }

  private boolean hasUnpairedSameTagBefore(final TagElement tag, final int begin) {
    return pairing.tagsWithin(begin, tag.begin()).stream()
        .anyMatch(
            other ->
                pairing.isUnpairedStartTag(other)
                    && other.normalizedName().equals(tag.normalizedName()));
  }

  private CheckError createCloseError(
      final TagArea area, final Range range, final AreaContent content) {
    final TagElement tag = area.tag();
    final Optional<TagElement> selfClosing = content.selfClosingSameTag();
    if (selfClosing.isPresent()) {
      return createError(
          tag.begin(),
          selfClosing.get().end(),
          List.of(
              new Replacement(
                  text.substring(tag.begin(), selfClosing.get().begin()) + closingTag(tag),
                  labelOf(tag.begin(), tag),
                  false)));
    }
    final List<Suggestion> suggestions = new ArrayList<>();
    suggestions.add(
        new Replacement(
            text.substring(range.begin(), range.end()) + closingTag(tag),
            labelOf(range.begin(), tag),
            area.automatic() && content.isSafeToClose() && !content.hasSameTag()));
    suggestions.addAll(formattingSuggestions(area, range, content));
    if (!content.hasContent()) {
      suggestions.add(
          new Replacement(
              text.substring(range.begin(), tag.begin()) + text.substring(tag.end(), range.end()),
              false));
    }
    return createError(range.begin(), range.end(), suggestions);
  }

  private List<Suggestion> formattingSuggestions(
      final TagArea area, final Range range, final AreaContent content) {
    final TagElement tag = area.tag();
    int apostrophes = 0;
    while (tag.end() + apostrophes < range.end()
        && text.charAt(tag.end() + apostrophes) == APOSTROPHE) {
      apostrophes++;
    }
    if (content.isBalanced() || !content.needsFormattingBeforeClosing(apostrophes)) {
      return List.of();
    }
    return List.of(
        new Replacement(
            text.substring(range.begin(), range.end())
                + text.substring(tag.end(), tag.end() + apostrophes)
                + closingTag(tag),
            text.substring(range.begin(), tag.end())
                + ELLIPSIS
                + text.substring(tag.end(), tag.end() + apostrophes)
                + closingTag(tag),
            false));
  }

  private String labelOf(final int begin, final TagElement tag) {
    return text.substring(begin, tag.end()) + ELLIPSIS + closingTag(tag);
  }

  static String closingTag(final TagElement tag) {
    return TagBuilder.from(tag.name()).withKind(TagKind.END).build();
  }

  private static CheckError createError(
      final int begin, final int end, final List<? extends Suggestion> suggestions) {
    return new CheckError(CheckAlgorithm532.ALGORITHM_NUMBER, begin, end, suggestions);
  }
}
