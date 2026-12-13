package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a064;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.web.util.HtmlUtils;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentedText;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingMarkup;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;

record LinkTextMatch(String before, String text, String after, boolean automatic, boolean risk) {

  private static final String CHARACTERS_BEFORE = "«'`‘\"„“” \u00A0\u202F.,()–־—";
  private static final String CHARACTERS_AFTER = "»'`‘\"„“” \u00A0\u202F.,();:–־—";
  private static final String NON_BREAKING_SPACE_ENTITY = "&nbsp;";
  private static final String UNSAFE_CHARACTERS = "[]{}|<>#";
  private static final Pattern LINE_BREAK_AT_END =
      Pattern.compile("(.*?)\\s*(<br\\s*/?\\s*>)\\s*", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
  private static final char APOSTROPHE = '\'';
  private static final char OPENING_QUOTE = '‘';
  private static final char UNDERSCORE = '_';
  private static final String ONLY_BEFORE_IGNORED = ".";
  private static final Pattern FILE_EXTENSION_OR_NUMBER =
      Pattern.compile("[\\p{L}\\p{N}]{1,4}|\\p{N}.*", Pattern.DOTALL);
  private static final String ONLY_AFTER_IGNORED = "'";
  private static final String LINK_END = "]]";
  private static final char ANCHOR = '#';
  private static final char PREFIX_SEPARATOR = ':';

  static Optional<LinkTextMatch> find(final PageAnalysis analysis, final InternalLinkElement link) {
    final String linkText = link.text();
    final String anchor = link.anchor();
    final boolean hasAnchor = anchor != null && !anchor.isBlank();
    if (linkText == null) {
      return Optional.empty();
    }
    if (hasAnchor && link.target().isBlank()) {
      final String anchorTarget = ANCHOR + anchor;
      return find(analysis, link, linkText, anchorTarget, anchorTarget::equals);
    }
    if (hasAnchor || link.title() == null) {
      return Optional.empty();
    }
    return find(
        analysis,
        link,
        linkText,
        link.target().strip(),
        candidate -> isSameTitle(analysis, link, candidate));
  }

  static Optional<LinkTextMatch> find(
      final PageAnalysis analysis, final InterwikiLinkElement link) {
    final String linkText = link.text();
    if (linkText == null || link.anchor() != null) {
      return Optional.empty();
    }
    return find(
        analysis,
        link,
        linkText,
        link.prefix() + PREFIX_SEPARATOR + link.target(),
        candidate -> isSameInterwikiLink(link, candidate));
  }

  private static Optional<LinkTextMatch> find(
      final PageAnalysis analysis,
      final Element link,
      final String linkText,
      final String target,
      final Predicate<String> sameTarget) {
    final boolean commented =
        analysis.getComments().stream()
            .anyMatch(comment -> comment.begin() >= link.begin() && comment.end() <= link.end());
    final String text = withoutComments(analysis, link, linkText);
    return find(analysis, link, linkText, text, target, sameTarget)
        .map(found -> commented ? found.withoutAutomatic() : found);
  }

  private static String withoutComments(
      final PageAnalysis analysis, final Element link, final String linkText) {
    final int textEnd = link.end() - LINK_END.length();
    return new CommentedText(analysis.getText(), analysis.getComments())
        .withoutComments(textEnd - linkText.length(), textEnd);
  }

  private LinkTextMatch withoutAutomatic() {
    return new LinkTextMatch(before, text, after, false, risk);
  }

  private static Optional<LinkTextMatch> find(
      final PageAnalysis analysis,
      final Element link,
      final String linkText,
      final String text,
      final String target,
      final Predicate<String> sameTarget) {
    if (sameTarget.test(text)) {
      return Optional.of(new LinkTextMatch("", text, "", text.indexOf(UNDERSCORE) < 0, false));
    }
    final Matcher lineBreak = LINE_BREAK_AT_END.matcher(text);
    if (lineBreak.matches() && sameTarget.test(lineBreak.group(1))) {
      return Optional.of(
          new LinkTextMatch("", lineBreak.group(1), lineBreak.group(2), false, false));
    }
    return findPaddedMatch(analysis, link, linkText, text, target, sameTarget);
  }

  private static Optional<LinkTextMatch> findPaddedMatch(
      final PageAnalysis analysis,
      final Element link,
      final String linkText,
      final String text,
      final String target,
      final Predicate<String> sameTarget) {
    final int before = countPaddingBefore(text, target);
    final int after = countPaddingAfter(text, target, before);
    if (before + after == 0 || text.length() <= before + after) {
      return Optional.empty();
    }
    final String paddingBefore = text.substring(0, before);
    final String paddingAfter = text.substring(text.length() - after);
    final String textWithoutPadding = text.substring(before, text.length() - after);
    if (isIgnoredPadding(paddingBefore, paddingAfter, textWithoutPadding)
        || !sameTarget.test(textWithoutPadding)) {
      return Optional.empty();
    }
    final boolean risk = isApostropheRisk(analysis.getText(), link, paddingBefore, paddingAfter);
    final boolean automatic =
        (!risk || isBoldAndItalic(analysis, link, linkText, paddingBefore, paddingAfter))
            && textWithoutPadding.indexOf(UNDERSCORE) < 0
            && analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id;
    return Optional.of(
        new LinkTextMatch(paddingBefore, textWithoutPadding, paddingAfter, automatic, risk));
  }

  private static int countPaddingBefore(final String text, final String target) {
    int before = 0;
    int length = paddingLengthAt(text, target, before);
    while (length > 0) {
      before += length;
      length = paddingLengthAt(text, target, before);
    }
    return before;
  }

  private static int paddingLengthAt(final String text, final String target, final int index) {
    if (index >= text.length() || target.charAt(0) == text.charAt(index)) {
      return 0;
    }
    if (text.startsWith(NON_BREAKING_SPACE_ENTITY, index)) {
      return NON_BREAKING_SPACE_ENTITY.length();
    }
    return CHARACTERS_BEFORE.indexOf(text.charAt(index)) >= 0 ? 1 : 0;
  }

  private static int countPaddingAfter(final String text, final String target, final int before) {
    int after = 0;
    int length = paddingLengthBefore(text, target, before, text.length());
    while (length > 0) {
      after += length;
      length = paddingLengthBefore(text, target, before, text.length() - after);
    }
    return after;
  }

  private static int paddingLengthBefore(
      final String text, final String target, final int before, final int end) {
    if (end <= 0
        || (target.charAt(target.length() - 1) == text.charAt(end - 1)
            && end - before <= target.length())) {
      return 0;
    }
    if (text.startsWith(NON_BREAKING_SPACE_ENTITY, end - NON_BREAKING_SPACE_ENTITY.length())) {
      return NON_BREAKING_SPACE_ENTITY.length();
    }
    return CHARACTERS_AFTER.indexOf(text.charAt(end - 1)) >= 0 ? 1 : 0;
  }

  private static boolean isIgnoredPadding(
      final String paddingBefore, final String paddingAfter, final String textWithoutPadding) {
    return (ONLY_BEFORE_IGNORED.equals(paddingBefore)
            && paddingAfter.isEmpty()
            && FILE_EXTENSION_OR_NUMBER.matcher(textWithoutPadding).matches())
        || (paddingBefore.isEmpty() && ONLY_AFTER_IGNORED.equals(paddingAfter));
  }

  private static boolean isApostropheRisk(
      final String pageText,
      final Element link,
      final String paddingBefore,
      final String paddingAfter) {
    final boolean riskBefore =
        link.begin() > 0
            && pageText.charAt(link.begin() - 1) == APOSTROPHE
            && paddingBefore.indexOf(APOSTROPHE) == 0;
    final boolean riskAfter =
        link.end() < pageText.length()
            && pageText.charAt(link.end()) == APOSTROPHE
            && !paddingAfter.isEmpty()
            && paddingAfter.charAt(paddingAfter.length() - 1) == APOSTROPHE;
    return riskBefore || riskAfter || paddingAfter.indexOf(OPENING_QUOTE) == 0;
  }

  private static boolean isBoldAndItalic(
      final PageAnalysis analysis,
      final Element link,
      final String linkText,
      final String paddingBefore,
      final String paddingAfter) {
    final String pageText = analysis.getText();
    final int textEnd = link.end() - LINK_END.length();
    final FormattingMarkup textOpening =
        new FormattingMarkup(
            textEnd - linkText.length(), textEnd - linkText.length() + paddingBefore.length());
    final FormattingMarkup textClosing =
        new FormattingMarkup(textEnd - paddingAfter.length(), textEnd);
    final FormattingMarkup linkOpening =
        new FormattingMarkup(skipApostrophesBackward(pageText, link.begin()), link.begin());
    final FormattingMarkup linkClosing =
        new FormattingMarkup(link.end(), skipApostrophesForward(pageText, link.end()));
    final List<FormattingElement> formattings = analysis.getFormattings();
    return formattings.stream()
        .filter(outer -> linkOpening.equals(outer.opening()) && linkClosing.equals(outer.closing()))
        .anyMatch(
            outer ->
                formattings.stream()
                    .anyMatch(
                        inner ->
                            inner.type() != outer.type()
                                && textOpening.equals(inner.opening())
                                && textClosing.equals(inner.closing())));
  }

  static int skipApostrophesBackward(final String text, final int index) {
    int begin = index;
    while (begin > 0 && text.charAt(begin - 1) == APOSTROPHE) {
      begin--;
    }
    return begin;
  }

  static int skipApostrophesForward(final String text, final int index) {
    int end = index;
    while (end < text.length() && text.charAt(end) == APOSTROPHE) {
      end++;
    }
    return end;
  }

  private static boolean isSameTitle(
      final PageAnalysis analysis, final InternalLinkElement link, final String text) {
    return !text.isBlank()
        && text.charAt(0) != PREFIX_SEPARATOR
        && text.charAt(0) != '/'
        && hasOnlySafeCharacters(text)
        && analysis
            .normalizeTitle(text, CommonNamespaces.MAIN.id)
            .filter(title -> title.equals(link.title()))
            .isPresent();
  }

  private static boolean isSameInterwikiLink(final InterwikiLinkElement link, final String text) {
    final int separator = text.indexOf(PREFIX_SEPARATOR);
    return separator > 0
        && hasOnlySafeCharacters(text)
        && text.substring(0, separator).equalsIgnoreCase(link.prefix())
        && text.substring(separator + 1).equals(link.target());
  }

  private static boolean hasOnlySafeCharacters(final String text) {
    return HtmlUtils.htmlUnescape(text)
        .chars()
        .noneMatch(character -> UNSAFE_CHARACTERS.indexOf(character) >= 0);
  }
}
