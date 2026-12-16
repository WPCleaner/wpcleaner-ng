package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a515;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.link.ImagemapLinkLine;

@Component
public class CheckAlgorithm515 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 515;
  private static final String BOLD = "'''";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final RedirectsToPage redirects = RedirectsToPage.of(analysis);
    final List<CompleteTagElement> imagemaps = analysis.getCompleteTags(WikiTagType.IMAGEMAP);
    return analysis.getInternalLinks().stream()
        .filter(link -> link.title() != null && redirects.contains(link.title()))
        .map(link -> createError(analysis.getText(), imagemaps, link))
        .toList();
  }

  private static CheckError createError(
      final String text, final List<CompleteTagElement> imagemaps, final InternalLinkElement link) {
    return imagemaps.stream()
        .filter(link::isInside)
        .findFirst()
        .map(imagemap -> ImagemapLinkLine.createError(ALGORITHM_NUMBER, text, imagemap, link))
        .orElseGet(() -> createLinkError(link));
  }

  private static CheckError createLinkError(final InternalLinkElement link) {
    return new CheckError(
        ALGORITHM_NUMBER,
        link.begin(),
        link.end(),
        List.of(
            new Replacement(link.displayedText(), false),
            new Replacement(BOLD + link.displayedText() + BOLD, false)));
  }
}
