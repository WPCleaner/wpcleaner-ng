package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.TagType;

final class TagPairing {

  private final List<TagElement> allTags;
  private final List<CompleteTagElement> completeTags;
  private final Set<TagElement> pairedTags;

  private TagPairing(final List<TagElement> tags, final List<CompleteTagElement> completeTags) {
    this.allTags = tags;
    this.completeTags = completeTags;
    this.pairedTags = new HashSet<>();
    completeTags.forEach(
        complete -> {
          pairedTags.add(complete.startTag());
          pairedTags.add(complete.endTag());
        });
  }

  static TagPairing of(final PageAnalysis analysis) {
    return new TagPairing(analysis.getTags(), analysis.getCompleteTags());
  }

  List<TagElement> tags() {
    return allTags;
  }

  boolean isUnpaired(final TagElement tag) {
    return tag.kind() != TagKind.SELF_CLOSING
        && tag.type().map(type -> !type.isVoid()).orElse(false)
        && !pairedTags.contains(tag);
  }

  boolean isUnpairedStartTag(final TagElement tag) {
    return tag.kind() == TagKind.START && isUnpaired(tag);
  }

  Optional<TagElement> findTagBeginningAt(final int index) {
    return allTags.stream().filter(tag -> tag.begin() == index).findFirst();
  }

  Optional<CompleteTagElement> findCompleteTag(final int begin, final int end) {
    return completeTags.stream()
        .filter(complete -> complete.begin() == begin && complete.end() == end)
        .findFirst();
  }

  List<TagElement> tagsWithin(final int begin, final int end) {
    return allTags.stream().filter(tag -> begin <= tag.begin() && tag.end() <= end).toList();
  }

  boolean isInside(final int index, final TagType type) {
    return completeTags.stream()
        .anyMatch(
            complete -> complete.is(type) && complete.begin() < index && index < complete.end());
  }
}
