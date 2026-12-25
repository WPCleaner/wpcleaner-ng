package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

final class MisnestedTags {

  private static final String ELLIPSIS = "...";
  private static final Set<HtmlTagType> BLOCK_TAGS = Set.of(HtmlTagType.CENTER, HtmlTagType.DIV);
  private static final Set<HtmlTagType> INLINE_TAGS =
      Set.of(
          HtmlTagType.BIG,
          HtmlTagType.FONT,
          HtmlTagType.S,
          HtmlTagType.SMALL,
          HtmlTagType.SPAN,
          HtmlTagType.SUB,
          HtmlTagType.SUP,
          HtmlTagType.U);

  private final Page page;

  MisnestedTags(final Page page) {
    this.page = page;
  }

  Optional<CheckError> analyze(final CompleteTagElement first) {
    return findCrossingTag(first)
        .map(
            second ->
                closeInOrder(first, second)
                    .or(() -> openInOrder(first, second))
                    .orElseGet(() -> reportOnly(second)));
  }

  private Optional<CompleteTagElement> findCrossingTag(final CompleteTagElement first) {
    return page.tags().stream()
        .dropWhile(second -> second.begin() < first.startTag().end())
        .takeWhile(second -> second.begin() < first.endTag().begin())
        .filter(second -> second.end() > first.end())
        .findFirst();
  }

  private Optional<CheckError> closeInOrder(
      final CompleteTagElement first, final CompleteTagElement second) {
    if (!canContain(first, second)
        || !page.containsOnly(
            first.end(), second.endTag().begin(), SkippedCharacters.SPACES_AND_NEW_LINES)) {
      return Optional.empty();
    }
    final String replacement =
        textBetween(second.begin(), first.endTag().begin())
            + textBetween(first.end(), second.end())
            + textOf(first.endTag());
    final String label =
        textOf(second.startTag()) + ELLIPSIS + textOf(second.endTag()) + textOf(first.endTag());
    return Optional.of(createError(second.begin(), second.end(), replacement, label));
  }

  private Optional<CheckError> openInOrder(
      final CompleteTagElement first, final CompleteTagElement second) {
    if (!canContain(second, first)
        || !page.containsOnly(
            first.startTag().end(), second.begin(), SkippedCharacters.SPACES_AND_NEW_LINES)) {
      return Optional.empty();
    }
    final String replacement =
        textOf(second.startTag())
            + textBetween(first.begin(), second.begin())
            + textBetween(second.startTag().end(), first.end());
    final String label =
        textOf(second.startTag()) + textOf(first.startTag()) + ELLIPSIS + textOf(first.endTag());
    return Optional.of(createError(first.begin(), first.end(), replacement, label));
  }

  private static boolean canContain(
      final CompleteTagElement outer, final CompleteTagElement inner) {
    if (isAnyOf(outer, BLOCK_TAGS)) {
      return isAnyOf(inner, BLOCK_TAGS) || isAnyOf(inner, INLINE_TAGS);
    }
    return isAnyOf(outer, INLINE_TAGS) && isAnyOf(inner, INLINE_TAGS);
  }

  private static boolean isAnyOf(final CompleteTagElement tag, final Set<HtmlTagType> types) {
    return types.stream().anyMatch(tag::is);
  }

  private CheckError createError(
      final int begin, final int end, final String replacement, final String label) {
    return new CheckError(
        CheckAlgorithm539.ERROR_NUMBER,
        begin,
        end,
        List.of(new Replacement(replacement, label, true)));
  }

  private CheckError reportOnly(final CompleteTagElement tag) {
    return new CheckError(
        CheckAlgorithm539.ERROR_NUMBER, tag.begin(), tag.startTag().end(), List.of());
  }

  private String textOf(final TagElement tag) {
    return textBetween(tag.begin(), tag.end());
  }

  private String textBetween(final int begin, final int end) {
    return page.text().substring(begin, end);
  }
}
