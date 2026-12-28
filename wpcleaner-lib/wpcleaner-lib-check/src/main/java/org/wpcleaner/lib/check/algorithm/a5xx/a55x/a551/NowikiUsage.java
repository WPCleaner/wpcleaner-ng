package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a551;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;

final class NowikiUsage {

  private NowikiUsage() {}

  static boolean hasVisibleContent(final PageAnalysis analysis, final Line line) {
    return analysis.getCompleteTags(WikiTagType.NOWIKI).stream()
        .filter(tag -> tag.begin() < line.end() && tag.end() > line.begin())
        .anyMatch(tag -> !isBlankOnLine(analysis.getText(), tag, line));
  }

  static boolean hasUnclosedTag(final PageAnalysis analysis, final Line line) {
    return analysis.getTags().stream()
        .filter(tag -> tag.begin() >= line.begin() && tag.begin() < line.end())
        .filter(tag -> tag.is(WikiTagType.NOWIKI) && tag.kind() != TagKind.SELF_CLOSING)
        .anyMatch(tag -> !isPaired(analysis, tag));
  }

  private static boolean isBlankOnLine(
      final String text, final CompleteTagElement tag, final Line line) {
    return tag.begin() >= line.begin()
        && tag.end() <= line.end()
        && text.substring(tag.startTag().end(), tag.endTag().begin()).isBlank();
  }

  private static boolean isPaired(final PageAnalysis analysis, final TagElement tag) {
    return analysis.getCompleteTags(WikiTagType.NOWIKI).stream()
        .anyMatch(pair -> pair.startTag().equals(tag) || pair.endTag().equals(tag));
  }
}
