package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a535;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;

final class WrappedLinks {

  private static final String LINK_START = "[[";
  private static final String LINK_END = "]]";
  private static final String EXTERNAL_LINK_START = "[";
  private static final String EXTERNAL_LINK_END = "]";
  private static final String COLON = ":";
  private static final String SPACE = " ";
  private static final String PIPE = "|";
  private static final String ANCHOR = "#";

  private final PageAnalysis analysis;

  WrappedLinks(final PageAnalysis analysis) {
    this.analysis = analysis;
  }

  Optional<Element> findLinkCovering(final Element content) {
    return Stream.<Element>concat(
            Stream.concat(
                analysis.getInternalLinks().stream(), analysis.getInterwikiLinks().stream()),
            analysis.getExternalLinks().stream().filter(ExternalLinkElement::bracketed))
        .filter(link -> link.begin() == content.begin() && link.end() == content.end())
        .findFirst();
  }

  Optional<String> linkWithFontInside(
      final Element link, final String fontStart, final String fontEnd) {
    return switch (link) {
      case InternalLinkElement internalLink ->
          Optional.of(
              InternalLinkBuilder.from(internalLink)
                  .withText(fontStart + internalLink.displayedText() + fontEnd)
                  .build());
      case InterwikiLinkElement interwikiLink ->
          Optional.of(withFontInside(interwikiLink, fontStart, fontEnd));
      case ExternalLinkElement externalLink -> withFontInside(externalLink, fontStart, fontEnd);
      default -> Optional.empty();
    };
  }

  private static String withFontInside(
      final InterwikiLinkElement link, final String fontStart, final String fontEnd) {
    final String target =
        link.prefix()
            + COLON
            + link.target()
            + (link.anchor() == null ? "" : ANCHOR + link.anchor());
    final String displayedText = link.text() == null ? target : link.text();
    return LINK_START
        + (link.leadingColon() ? COLON : "")
        + target
        + PIPE
        + fontStart
        + displayedText
        + fontEnd
        + LINK_END;
  }

  private static Optional<String> withFontInside(
      final ExternalLinkElement link, final String fontStart, final String fontEnd) {
    if (link.text() == null) {
      return Optional.empty();
    }
    return Optional.of(
        EXTERNAL_LINK_START
            + link.target()
            + SPACE
            + fontStart
            + link.text()
            + fontEnd
            + EXTERNAL_LINK_END);
  }
}
