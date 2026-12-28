package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a554;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.gallery.GalleryElement;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm554 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 554;
  private static final char PARAMETER_SEPARATOR = '|';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<GalleryElement> galleries = analysis.getGalleries();
    if (galleries.isEmpty()) {
      return List.of();
    }
    return analysis.getClosedTags(WikiTagType.NOWIKI).stream()
        .filter(nowiki -> galleries.stream().anyMatch(gallery -> contains(gallery, nowiki)))
        .map(nowiki -> createError(analysis, nowiki))
        .toList();
  }

  private static boolean contains(final GalleryElement gallery, final ClosedTagElement nowiki) {
    return nowiki.begin() >= gallery.begin() && nowiki.end() <= gallery.end();
  }

  private static CheckError createError(
      final PageAnalysis analysis, final ClosedTagElement nowiki) {
    final List<Replacement> replacements =
        isBlankParameterStart(analysis.getText(), nowiki)
            ? List.of(new Replacement("", analysis.getPageTitle().isInMainNamespace()))
            : List.of();
    return new CheckError(ALGORITHM_NUMBER, nowiki.begin(), nowiki.end(), replacements);
  }

  private static boolean isBlankParameterStart(final String text, final ClosedTagElement nowiki) {
    return nowiki.element() instanceof CompleteTagElement pair
        && text.charAt(pair.begin() - 1) == PARAMETER_SEPARATOR
        && text.substring(pair.startTag().end(), pair.endTag().begin()).isBlank();
  }
}
