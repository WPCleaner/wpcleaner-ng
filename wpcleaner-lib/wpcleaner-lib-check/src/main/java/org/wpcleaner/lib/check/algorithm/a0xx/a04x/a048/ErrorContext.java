package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a048;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

record ErrorContext(String text, int firstTitleBegin, @Nullable String apostropheTemplate) {

  private static final List<String> FOOTNOTE_ANCHOR_PREFIXES =
      List.of("cite", "fn", "ftn", "sdfootnote");
  private static final char APOSTROPHE = '\'';
  private static final String BOLD = "'''";

  CheckError createError(final InternalLinkElement link, final boolean boldFirst) {
    final String anchor = link.anchor();
    if (anchor != null) {
      return new CheckError(
          CheckAlgorithm048.ALGORITHM_NUMBER,
          link.begin(),
          link.end(),
          createAnchorReplacements(link, anchor));
    }
    final boolean apostropheBefore =
        link.begin() > 1
            && text.charAt(link.begin() - 1) == APOSTROPHE
            && text.charAt(link.begin() - 2) != APOSTROPHE;
    return new CheckError(
        CheckAlgorithm048.ALGORITHM_NUMBER,
        apostropheBefore ? link.begin() - 1 : link.begin(),
        link.end(),
        createReplacements(link, apostropheBefore, boldFirst));
  }

  private List<Replacement> createReplacements(
      final InternalLinkElement link, final boolean apostropheBefore, final boolean boldFirst) {
    final String prefix = apostropheBefore ? String.valueOf(APOSTROPHE) : "";
    final boolean inBold = isInBold(link);
    final boolean afterFirstTitle = link.end() > firstTitleBegin;
    final Replacement textReplacement =
        new Replacement(prefix + link.displayedText(), afterFirstTitle || inBold);
    final List<Replacement> boldReplacements =
        inBold ? List.of() : createBoldReplacements(link.displayedText(), apostropheBefore, prefix);
    return boldFirst && !afterFirstTitle
        ? Stream.concat(boldReplacements.stream(), Stream.of(textReplacement)).toList()
        : Stream.concat(Stream.of(textReplacement), boldReplacements.stream()).toList();
  }

  private List<Replacement> createBoldReplacements(
      final String displayedText, final boolean apostropheBefore, final String prefix) {
    final List<Replacement> replacements = new ArrayList<>();
    if (apostropheBefore && apostropheTemplate != null) {
      replacements.add(
          new Replacement(
              TemplateBuilder.from(apostropheTemplate).build() + BOLD + displayedText + BOLD,
              false));
    }
    replacements.add(new Replacement(prefix + BOLD + displayedText + BOLD, false));
    return List.copyOf(replacements);
  }

  private static List<Replacement> createAnchorReplacements(
      final InternalLinkElement link, final String anchor) {
    if (anchor.isEmpty()) {
      return List.of();
    }
    final String linkText = link.text();
    if (linkText == null || linkText.isBlank()) {
      return List.of(
          new Replacement(createAnchorLink(anchor, anchor), false),
          new Replacement(createAnchorLink(anchor, link.displayedText()), false));
    }
    final boolean footnote = FOOTNOTE_ANCHOR_PREFIXES.stream().anyMatch(anchor::startsWith);
    return List.of(new Replacement(createAnchorLink(anchor, linkText), !footnote));
  }

  private static String createAnchorLink(final String anchor, final String linkText) {
    return InternalLinkBuilder.to("").withAnchor(anchor).withText(linkText).build();
  }

  private boolean isInBold(final InternalLinkElement link) {
    final int boldBegin = link.begin() - BOLD.length();
    return boldBegin >= 0
        && text.startsWith(BOLD, boldBegin)
        && (boldBegin == 0 || text.charAt(boldBegin - 1) != APOSTROPHE)
        && text.startsWith(BOLD, link.end())
        && (link.end() + BOLD.length() >= text.length()
            || text.charAt(link.end() + BOLD.length()) != APOSTROPHE);
  }
}
