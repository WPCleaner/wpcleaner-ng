package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a065;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm065 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 65;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final Map<Integer, TagElement> breaks =
        analysis.getTags().stream()
            .filter(tag -> tag.type().filter(HtmlTagType.BR::equals).isPresent())
            .collect(Collectors.toMap(TagElement::end, tag -> tag));
    if (breaks.isEmpty()) {
      return List.of();
    }
    final String text = analysis.getText();
    return analysis.getImages().stream()
        .flatMap(image -> image.findCaption().stream())
        .map(caption -> findTrailingBreaks(text, breaks, caption))
        .flatMap(Optional::stream)
        .toList();
  }

  private static Optional<CheckError> findTrailingBreaks(
      final String text, final Map<Integer, TagElement> breaks, final ImageParameter caption) {
    final int errorEnd = skipWhitespace(text, caption.begin(), caption.end());
    int errorBegin = errorEnd;
    TagElement lineBreak = breaks.get(errorBegin);
    while (lineBreak != null) {
      errorBegin = lineBreak.begin();
      lineBreak = breaks.get(skipWhitespace(text, caption.begin(), errorBegin));
    }
    if (errorBegin == errorEnd) {
      return Optional.empty();
    }
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER, errorBegin, errorEnd, List.of(new Replacement("", false))));
  }

  private static int skipWhitespace(final String text, final int begin, final int end) {
    int index = end;
    while (index > begin && Character.isWhitespace(text.charAt(index - 1))) {
      index--;
    }
    return index;
  }
}
