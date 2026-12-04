package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a066;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm066 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 66;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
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
        .map(caption -> findFullSmallCaption(text, smallTags, caption))
        .flatMap(Optional::stream)
        .toList();
  }

  private static Optional<CheckError> findFullSmallCaption(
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
    return removeSmallTags(text, captionTags, captionBegin, captionEnd)
        .map(
            contents ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    captionBegin,
                    captionEnd,
                    List.of(
                        new Replacement(
                            contents,
                            GT._T(
                                "Remove %s tags",
                                TagBuilder.from(HtmlTagType.SMALL.getNormalizedName()).build()),
                            false))));
  }

  private static Optional<String> removeSmallTags(
      final String text,
      final List<TagElement> captionTags,
      final int captionBegin,
      final int captionEnd) {
    final StringBuilder contents = new StringBuilder();
    int position = captionBegin;
    int depth = 0;
    for (final TagElement smallTag : captionTags) {
      if (depth == 0 && smallTag.begin() > position) {
        return Optional.empty();
      }
      contents.append(text, position, smallTag.begin());
      position = smallTag.end();
      if (smallTag.kind() == TagKind.START) {
        depth++;
      } else if (smallTag.kind() == TagKind.END) {
        depth = Math.max(0, depth - 1);
      }
    }
    if (depth == 0 && position < captionEnd) {
      return Optional.empty();
    }
    return Optional.of(contents.append(text, position, captionEnd).toString());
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
