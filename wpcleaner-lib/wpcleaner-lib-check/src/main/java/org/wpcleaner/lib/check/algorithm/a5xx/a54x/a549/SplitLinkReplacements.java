package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a549;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.lib.check.Replacement;

final class SplitLinkReplacements {

  private static final String ITALIC = "''";
  private static final char APOSTROPHE = '\'';
  private static final char ANCHOR = '#';

  private final PageAnalysis analysis;
  private final SplitLink splitLink;
  private final boolean automaticAllowed;
  private final Map<String, Replacement> replacements = new LinkedHashMap<>();

  private SplitLinkReplacements(final PageAnalysis analysis, final SplitLink splitLink) {
    this.analysis = analysis;
    this.splitLink = splitLink;
    this.automaticAllowed = analysis.getPageTitle().isInMainNamespace();
  }

  static List<Replacement> of(final PageAnalysis analysis, final SplitLink splitLink) {
    final SplitLinkReplacements builder = new SplitLinkReplacements(analysis, splitLink);
    builder.addUnsplitItalic();
    builder.addMergedLink(MergedText.of(splitLink));
    builder.addLastLinkAsText();
    builder.addSingleLinkAlternatives();
    return List.copyOf(builder.replacements.values());
  }

  private void addUnsplitItalic() {
    final String text = analysis.getText();
    final int end = splitLink.end();
    if (splitLink.links().size() != 2
        || !ITALIC.equals(splitLink.separators().getFirst())
        || !text.startsWith(ITALIC, end)) {
      return;
    }
    add(
        fromEndOfFirstLink(),
        !isApostrophe(splitLink.begin() - 1) && !isApostrophe(end + ITALIC.length()));
  }

  private boolean isApostrophe(final int index) {
    final String text = analysis.getText();
    return index >= 0 && index < text.length() && text.charAt(index) == APOSTROPHE;
  }

  private void addMergedLink(final MergedText mergedText) {
    if (mergedText.text().isEmpty()) {
      return;
    }
    add(
        InternalLinkBuilder.from(splitLink.first())
            .withText(mergedText.text())
            .withLinkTrail(analysis.getLinkTrail())
            .build(),
        mergedText.automatic());
  }

  private void addLastLinkAsText() {
    final InternalLinkElement last = splitLink.last();
    final String lastText = last.displayedText();
    add(
        upToLastLink() + lastText,
        LinkText.of(lastText).isOnlyPunctuation() && !fullTarget(last).endsWith(lastText.strip()));
  }

  private void addSingleLinkAlternatives() {
    add(splitLink.first().displayedText() + fromEndOfFirstLink(), false);
    add(upToLastLink(), false);
    add(fromEndOfFirstLink(), false);
  }

  private String upToLastLink() {
    return analysis.getText().substring(splitLink.begin(), splitLink.last().begin());
  }

  private String fromEndOfFirstLink() {
    return analysis.getText().substring(splitLink.first().end(), splitLink.end());
  }

  private static String fullTarget(final InternalLinkElement link) {
    return link.anchor() == null ? link.target() : link.target() + ANCHOR + link.anchor();
  }

  private void add(final String text, final boolean automatic) {
    replacements.putIfAbsent(text, new Replacement(text, automatic && automaticAllowed));
  }
}
