package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a548;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.lib.check.Replacement;

record LabelledLink(int begin, int end, String label, int labelEnd, Kind kind, String target) {

  private static final int EXTERNAL_LINK_CLOSING_LENGTH = 1;
  private static final int WIKI_LINK_CLOSING_LENGTH = 2;

  enum Kind {
    INTERNAL,
    EXTERNAL,
    INTERWIKI
  }

  static Optional<LabelledLink> of(final InternalLinkElement link) {
    return Optional.ofNullable(link.text())
        .map(
            label ->
                new LabelledLink(
                    link.begin(), link.end(), label, link.textEnd(), Kind.INTERNAL, link.target()));
  }

  static Optional<LabelledLink> of(final ExternalLinkElement link) {
    return Optional.ofNullable(link.text())
        .filter(label -> link.bracketed())
        .map(
            label ->
                new LabelledLink(
                    link.begin(),
                    link.end(),
                    label,
                    link.end() - EXTERNAL_LINK_CLOSING_LENGTH,
                    Kind.EXTERNAL,
                    link.target()));
  }

  static Optional<LabelledLink> of(final InterwikiLinkElement link) {
    return Optional.ofNullable(link.text())
        .map(
            label ->
                new LabelledLink(
                    link.begin(),
                    link.end(),
                    label,
                    link.end() - WIKI_LINK_CLOSING_LENGTH,
                    Kind.INTERWIKI,
                    link.target()));
  }

  Replacement replacement(final PageAnalysis analysis, final TrailingPunctuation punctuation) {
    return punctuation.isWholeLabel(label)
        ? removeLink(punctuation)
        : movePunctuationAfterLink(analysis, punctuation);
  }

  private Replacement removeLink(final TrailingPunctuation punctuation) {
    final boolean automatic =
        kind == Kind.INTERNAL && punctuation.isSingleCharacter() && !isInTarget(punctuation);
    return new Replacement(punctuation.text(), automatic);
  }

  private Replacement movePunctuationAfterLink(
      final PageAnalysis analysis, final TrailingPunctuation punctuation) {
    final String text = analysis.getText();
    final String movedPunctuation =
        text.substring(begin, labelEnd - punctuation.text().length())
            + text.substring(labelEnd, end)
            + punctuation.text();
    final boolean automatic = !isInTarget(punctuation) && !hasLinkTrail(analysis);
    return new Replacement(movedPunctuation, automatic);
  }

  private boolean isInTarget(final TrailingPunctuation punctuation) {
    return kind == Kind.INTERNAL && target.endsWith(punctuation.text().strip());
  }

  private boolean hasLinkTrail(final PageAnalysis analysis) {
    return kind != Kind.EXTERNAL && analysis.getLinkTrail().end(analysis.getText(), end) > end;
  }
}
