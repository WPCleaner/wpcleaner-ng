package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a535;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm535 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 535;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final WrappedLinks wrappedLinks = new WrappedLinks(analysis);
    return analysis.getCompleteTags(HtmlTagType.FONT).stream()
        .filter(FontTags::isColoredFont)
        .flatMap(fontTag -> toError(analysis, wrappedLinks, fontTag).stream())
        .toList();
  }

  private static Optional<CheckError> toError(
      final PageAnalysis analysis,
      final WrappedLinks wrappedLinks,
      final CompleteTagElement fontTag) {
    final String text = analysis.getText();
    final Element content = FontTags.trimmedContent(text, fontTag);
    return wrappedLinks
        .findLinkCovering(content)
        .map(
            link -> {
              final String prefix = text.substring(fontTag.startTag().end(), content.begin());
              final String suffix = text.substring(content.end(), fontTag.endTag().begin());
              final List<Replacement> replacements =
                  wrappedLinks
                      .linkWithFontInside(
                          link,
                          text.substring(fontTag.startTag().begin(), fontTag.startTag().end()),
                          text.substring(fontTag.endTag().begin(), fontTag.endTag().end()))
                      .map(
                          wrapped ->
                              new Replacement(
                                  prefix + wrapped + suffix, FontTags.hasOnlyColor(fontTag)))
                      .stream()
                      .toList();
              return new CheckError(ALGORITHM_NUMBER, fontTag.begin(), fontTag.end(), replacements);
            });
  }
}
