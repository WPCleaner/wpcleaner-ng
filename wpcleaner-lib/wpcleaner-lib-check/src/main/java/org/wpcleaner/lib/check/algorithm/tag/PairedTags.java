package org.wpcleaner.lib.check.algorithm.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagElement;

public final class PairedTags {

  private final Set<TagElement> tags;

  private PairedTags(final Set<TagElement> tags) {
    this.tags = tags;
  }

  public static PairedTags of(final Collection<CompleteTagElement> completeTags) {
    return new PairedTags(
        completeTags.stream()
            .flatMap(completeTag -> Stream.of(completeTag.startTag(), completeTag.endTag()))
            .collect(Collectors.toUnmodifiableSet()));
  }

  public boolean contains(final TagElement tag) {
    return tags.contains(tag);
  }
}
