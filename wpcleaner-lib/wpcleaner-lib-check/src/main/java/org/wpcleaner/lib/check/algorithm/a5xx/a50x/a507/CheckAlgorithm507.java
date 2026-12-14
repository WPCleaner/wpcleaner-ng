package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a507;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm507 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 507;
  private static final String CAPTION_ATTRIBUTE = "caption";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return analysis.getGalleries().stream()
        .map(gallery -> gallery.tag().startTag())
        .filter(CheckAlgorithm507::hasNoCaption)
        .map(tag -> new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of()))
        .toList();
  }

  private static boolean hasNoCaption(final TagElement galleryTag) {
    return galleryTag.attributes().stream()
        .filter(attribute -> CAPTION_ATTRIBUTE.equalsIgnoreCase(attribute.name()))
        .map(TagAttribute::value)
        .noneMatch(value -> value != null && !value.isBlank());
  }
}
