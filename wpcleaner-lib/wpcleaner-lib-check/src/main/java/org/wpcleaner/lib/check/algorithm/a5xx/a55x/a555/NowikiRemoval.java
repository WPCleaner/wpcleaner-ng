package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a555;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;
import org.wpcleaner.lib.check.algorithm.TextLines;

final class NowikiRemoval {

  private static final String SPACE = " ";
  private static final String URL_SLASHES = "//";
  private static final String UNSAFE_LINE_STARTS = " *:;\n";
  private static final char NEW_LINE = '\n';
  private static final char OPENING_PARENTHESIS = '(';
  private static final List<String> MAGIC_LINK_PREFIXES = List.of("ISBN", "ISSN", "PMID", "RFC");

  private final PageAnalysis analysis;
  private final String text;
  private final Nowiki nowiki;
  private final int tagBegin;
  private final int tagEnd;
  private final Word word;
  private final boolean lineBegin;
  private final String content;

  private NowikiRemoval(final PageAnalysis analysis, final Nowiki nowiki, final Word word) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.nowiki = nowiki;
    this.tagBegin = nowiki.tag().begin();
    this.tagEnd = nowiki.tag().end();
    this.word = word;
    this.lineBegin = TextLines.isLineBegin(text, tagBegin);
    this.content = lineBegin && nowiki.content().isBlank() ? "" : nowiki.content();
  }

  static List<Replacement> replacements(
      final PageAnalysis analysis, final Nowiki nowiki, final Word word) {
    return new NowikiRemoval(analysis, nowiki, word).replacements();
  }

  private List<Replacement> replacements() {
    final String prefix = text.substring(word.begin(), tagBegin);
    final String suffix = text.substring(tagEnd, word.end());
    final Optional<ExternalLinkElement> linkBefore = findLinkBefore();
    final boolean linkAfter =
        analysis.getExternalLinks().stream().anyMatch(link -> link.begin() == tagEnd);
    final boolean gluedToBareUrl =
        nowiki.isSelfClosing() && linkBefore.filter(link -> link.end() == tagBegin).isPresent();
    final boolean separatedFromUrl = gluedToBareUrl && isFollowedByWordOrParenthesis();
    final boolean keepsLinks =
        !linkAfter
            && (linkBefore.isEmpty()
                || separatedFromUrl
                || (gluedToBareUrl && isFollowedByLineEnd()));
    final Replacement removal =
        replacement(
            prefix + (separatedFromUrl ? SPACE : "") + content + suffix,
            keepsLinks && !isNearMagicLink() && !isNearUrlSlashes());
    if ((linkBefore.isEmpty() && !linkAfter) || separatedFromUrl) {
      return List.of(removal);
    }
    final String spaced =
        linkBefore.isPresent()
            ? prefix + SPACE + content + suffix
            : prefix + content + SPACE + suffix;
    return Stream.of(replacement(spaced, linkAfter), removal).toList();
  }

  private Replacement replacement(final String replacement, final boolean safe) {
    return new Replacement(
        replacement,
        safe && analysis.getPageTitle().isInMainNamespace() && !breaksLineStart(replacement));
  }

  private boolean breaksLineStart(final String replacement) {
    if (!lineBegin) {
      return false;
    }
    final String remaining = replacement + text.substring(word.end());
    return !remaining.isEmpty() && UNSAFE_LINE_STARTS.indexOf(remaining.charAt(0)) >= 0;
  }

  private Optional<ExternalLinkElement> findLinkBefore() {
    return analysis.getExternalLinks().stream()
        .filter(link -> link.begin() < tagBegin)
        .filter(link -> link.textBegin().orElse(link.textEnd()) >= tagBegin)
        .findFirst();
  }

  private boolean isFollowedByWordOrParenthesis() {
    return tagEnd < text.length()
        && (Character.isAlphabetic(text.charAt(tagEnd))
            || text.charAt(tagEnd) == OPENING_PARENTHESIS);
  }

  private boolean isFollowedByLineEnd() {
    return tagEnd >= text.length() || text.charAt(tagEnd) == NEW_LINE;
  }

  private boolean isNearMagicLink() {
    final String textBefore =
        text.substring(0, SkippedCharacters.WHITESPACE.backward(text, tagBegin));
    return MAGIC_LINK_PREFIXES.stream()
        .anyMatch(prefix -> content.contains(prefix) || textBefore.endsWith(prefix));
  }

  private boolean isNearUrlSlashes() {
    final int margin = URL_SLASHES.length();
    final String joined =
        text.substring(Math.max(0, tagBegin - margin), tagBegin)
            + content
            + text.substring(tagEnd, Math.min(text.length(), tagEnd + margin));
    return joined.contains(URL_SLASHES);
  }
}
