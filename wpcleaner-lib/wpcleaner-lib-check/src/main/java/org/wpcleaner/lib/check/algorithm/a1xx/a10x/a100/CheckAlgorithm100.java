package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a100;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm100 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 100;
  private static final Set<TagType> LIST_TYPES = Set.of(HtmlTagType.OL, HtmlTagType.UL);
  private static final Set<TagType> LIST_TAG_TYPES =
      Set.of(HtmlTagType.LI, HtmlTagType.OL, HtmlTagType.UL);
  private static final Pattern WIKITEXT_LIST_ITEM_PREFIX = Pattern.compile("[#*]+[ \\t]*");

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<CompleteTagElement> completeListTags =
        analysis.getCompleteTags().stream()
            .filter(tag -> isOfType(tag.startTag(), LIST_TAG_TYPES))
            .toList();
    final Set<TagElement> matchedTags =
        completeListTags.stream()
            .flatMap(tag -> Stream.of(tag.startTag(), tag.endTag()))
            .collect(Collectors.toSet());
    final List<CompleteTagElement> lists =
        completeListTags.stream().filter(tag -> isOfType(tag.startTag(), LIST_TYPES)).toList();
    final List<TagElement> listTags =
        analysis.getTags().stream().filter(tag -> isOfType(tag, LIST_TAG_TYPES)).toList();
    return listTags.stream()
        .filter(tag -> !matchedTags.contains(tag))
        .filter(tag -> !isItemInsideList(tag, lists))
        .filter(tag -> !isWikitextListItemStart(analysis.getText(), tag))
        .map(tag -> createError(analysis.getText(), tag, listTags))
        .toList();
  }

  private static boolean isOfType(final TagElement tag, final Set<TagType> types) {
    return tag.type().filter(types::contains).isPresent();
  }

  private static boolean isItemInsideList(
      final TagElement tag, final List<CompleteTagElement> lists) {
    return isOfType(tag, Set.of(HtmlTagType.LI))
        && lists.stream().anyMatch(list -> list.begin() < tag.begin() && tag.end() < list.end());
  }

  private static boolean isWikitextListItemStart(final String text, final TagElement tag) {
    final int lineStart = text.lastIndexOf('\n', tag.begin() - 1) + 1;
    return tag.kind() == TagKind.START
        && isOfType(tag, Set.of(HtmlTagType.LI))
        && WIKITEXT_LIST_ITEM_PREFIX.matcher(text.substring(lineStart, tag.begin())).matches();
  }

  private static CheckError createError(
      final String text, final TagElement tag, final List<TagElement> listTags) {
    return closeAtEndOfLine(text, tag, listTags)
        .orElseGet(
            () ->
                new CheckError(
                    ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of(new Replacement("", false))));
  }

  private static Optional<CheckError> closeAtEndOfLine(
      final String text, final TagElement tag, final List<TagElement> listTags) {
    if (tag.kind() != TagKind.START
        || !isOfType(tag, Set.of(HtmlTagType.LI))
        || !isAtLineStart(text, tag.begin())) {
      return Optional.empty();
    }
    final int endOfLine = text.indexOf('\n', tag.end());
    if (endOfLine < 0
        || hasListTagBetween(listTags, tag.end(), endOfLine)
        || !hasListTagAt(listTags, endOfLine + 1)) {
      return Optional.empty();
    }
    final String closedItem =
        text.substring(tag.begin(), endOfLine)
            + TagBuilder.from(tag.name()).withKind(TagKind.END).build();
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER, tag.begin(), endOfLine, List.of(new Replacement(closedItem, true))));
  }

  private static boolean isAtLineStart(final String text, final int index) {
    int previous = index;
    while (previous > 0 && text.charAt(previous - 1) == ' ') {
      previous--;
    }
    return previous == 0 || text.charAt(previous - 1) == '\n';
  }

  private static boolean hasListTagBetween(
      final List<TagElement> listTags, final int begin, final int end) {
    return listTags.stream().anyMatch(tag -> begin <= tag.begin() && tag.begin() < end);
  }

  private static boolean hasListTagAt(final List<TagElement> listTags, final int index) {
    return listTags.stream().anyMatch(tag -> tag.begin() == index);
  }
}
