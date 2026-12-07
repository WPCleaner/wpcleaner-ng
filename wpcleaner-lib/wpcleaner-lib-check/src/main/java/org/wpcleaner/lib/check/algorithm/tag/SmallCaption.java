package org.wpcleaner.lib.check.algorithm.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

public record SmallCaption(int begin, int end, List<TagElement> smallTags) {

  public SmallCaption {
    smallTags = List.copyOf(smallTags);
  }

  public static List<SmallCaption> find(final PageAnalysis analysis) {
    final List<TagElement> smallTags =
        analysis.getTags().stream()
            .filter(tag -> tag.type().filter(HtmlTagType.SMALL::equals).isPresent())
            .toList();
    if (smallTags.isEmpty()) {
      return List.of();
    }
    final String text = analysis.getText();
    return analysis.getImages().stream()
        .flatMap(image -> image.findCaption().stream())
        .map(caption -> fromCaption(text, smallTags, caption))
        .flatMap(Optional::stream)
        .toList();
  }

  private static Optional<SmallCaption> fromCaption(
      final String text, final List<TagElement> smallTags, final ImageParameter caption) {
    final int captionBegin = skipLeadingWhitespace(text, caption.begin(), caption.end());
    final int captionEnd = skipTrailingWhitespace(text, captionBegin, caption.end());
    final List<TagElement> captionTags =
        smallTags.stream()
            .filter(tag -> tag.begin() >= captionBegin && tag.end() <= captionEnd)
            .toList();
    if (captionTags.stream().noneMatch(tag -> tag.kind() == TagKind.START)) {
      return Optional.empty();
    }
    return Optional.of(new SmallCaption(captionBegin, captionEnd, captionTags));
  }

  public boolean isFullySmall() {
    int position = begin;
    int depth = 0;
    for (final TagElement smallTag : smallTags) {
      if (depth == 0 && smallTag.begin() > position) {
        return false;
      }
      position = smallTag.end();
      if (smallTag.kind() == TagKind.START) {
        depth++;
      } else if (smallTag.kind() == TagKind.END) {
        depth = Math.max(0, depth - 1);
      }
    }
    return depth > 0 || position >= end;
  }

  public CheckError toError(final int algorithm, final String text) {
    return new CheckError(
        algorithm,
        begin,
        end,
        List.of(
            new Replacement(
                withoutSmallTags(text),
                GT._T(
                    "Remove %s tags",
                    TagBuilder.from(HtmlTagType.SMALL.getNormalizedName()).build()),
                false)));
  }

  private String withoutSmallTags(final String text) {
    final StringBuilder contents = new StringBuilder();
    int position = begin;
    for (final TagElement smallTag : smallTags) {
      contents.append(text, position, smallTag.begin());
      position = smallTag.end();
    }
    return contents.append(text, position, end).toString();
  }

  private static int skipLeadingWhitespace(final String text, final int begin, final int end) {
    int index = begin;
    while (index < end && Character.isWhitespace(text.charAt(index))) {
      index++;
    }
    return index;
  }

  private static int skipTrailingWhitespace(final String text, final int begin, final int end) {
    int index = end;
    while (index > begin && Character.isWhitespace(text.charAt(index - 1))) {
      index--;
    }
    return index;
  }
}
