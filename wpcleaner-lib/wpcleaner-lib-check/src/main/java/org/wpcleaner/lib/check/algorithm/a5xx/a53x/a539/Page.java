package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;

record Page(PageAnalysis analysis, String text, List<CompleteTagElement> tags, List<Link> links) {

  static Page of(final PageAnalysis analysis) {
    final List<CompleteTagElement> tags =
        analysis.getCompleteTags().stream()
            .filter(tag -> tag.startTag().type().orElse(null) instanceof HtmlTagType)
            .toList();
    return new Page(analysis, analysis.getText(), tags, listLinks(analysis));
  }

  private static List<Link> listLinks(final PageAnalysis analysis) {
    return Stream.of(
            analysis.getInternalLinks().stream().map(Link::of),
            analysis.getImages().stream().map(Link::of),
            analysis.getExternalLinks().stream()
                .filter(ExternalLinkElement::bracketed)
                .map(Link::of))
        .flatMap(links -> links)
        .toList();
  }

  boolean containsOnly(final int from, final int to, final String characters) {
    for (int index = from; index < to; index++) {
      if (characters.indexOf(text.charAt(index)) < 0) {
        return false;
      }
    }
    return true;
  }
}
