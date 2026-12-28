package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a553;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.link.TitleViews;

final class NowikiSuggestions {

  private static final String SPACE = " ";
  private static final char ANCHOR = '#';
  private static final char CLOSING_PARENTHESIS = ')';
  private static final String SPACES = " \u00A0";
  private static final String PUNCTUATION = ",.;:!?()\"-\u2013\u2014";
  private static final String SAFE_FOLLOWERS = SPACES + PUNCTUATION + "'\n|<";
  private static final String EXTRACTABLE_LAST_CHARACTERS = SPACES + "-\u2013\u2014,:!?(";
  private static final int LINK_END_LENGTH = 2;

  private final PageAnalysis analysis;
  private final SeparationRules rules;
  private final NowikiAfterLink found;
  private final InternalLinkElement link;
  private final String suffix;
  private final Map<String, Boolean> replacements = new LinkedHashMap<>();
  private boolean automaticAvailable;

  private NowikiSuggestions(
      final PageAnalysis analysis, final SeparationRules rules, final NowikiAfterLink found) {
    this.analysis = analysis;
    this.rules = rules;
    this.found = found;
    this.link = found.link();
    this.suffix = analysis.getText().substring(found.tagEnd(), found.end());
    this.automaticAvailable = analysis.getPageTitle().isInMainNamespace();
  }

  static List<Suggestion> of(
      final PageAnalysis analysis, final SeparationRules rules, final NowikiAfterLink found) {
    final NowikiSuggestions builder = new NowikiSuggestions(analysis, rules, found);
    builder.addReplacements();
    return Stream.concat(builder.replacementSuggestions(), builder.views()).toList();
  }

  private void addReplacements() {
    if (suffix.isEmpty()) {
      add(linkSource(), isSafelyFollowed());
      return;
    }
    if (link.text() == null) {
      addSuffixToTarget();
    } else {
      addSuffixToText(link.text());
    }
    addSpaceBeforeSuffix();
    if (link.text() != null) {
      addLastCharacterOutOfLink(link.text());
    }
  }

  private void addSuffixToTarget() {
    add(linkSource() + suffix, rules.suffixes().contains(suffix));
    add(
        InternalLinkBuilder.to(link.displayedText() + suffix)
            .withColon(link.leadingColon())
            .build(),
        false);
    add(linkSource(), false);
  }

  private void addSuffixToText(final String text) {
    final String extendedText = text + suffix;
    add(
        linkWithText(extendedText),
        rules.suffixes().contains(suffix) || isNaturalText(extendedText));
    add(extendedText, false);
    addLastLetterOutOfLink(text);
  }

  private void addLastLetterOutOfLink(final String text) {
    final int spaceIndex = text.length() - 2;
    if (spaceIndex <= 0 || text.charAt(spaceIndex) != ' ') {
      return;
    }
    final String shortText = text.substring(0, spaceIndex);
    if (isNaturalText(shortText)) {
      final char letter = text.charAt(spaceIndex + 1);
      add(linkWithText(shortText) + SPACE + letter + suffix, Character.isLetter(letter));
    }
  }

  private void addSpaceBeforeSuffix() {
    final char lastCharacter = lastCharacterInLink();
    if (SPACES.indexOf(lastCharacter) >= 0) {
      final String source = linkSource();
      final int lastIndex = source.length() - LINK_END_LENGTH - 1;
      add(source.substring(0, lastIndex) + source.substring(lastIndex + 1) + SPACE + suffix, true);
    } else {
      add(linkSource() + SPACE + suffix, isSeparateWord(lastCharacter));
    }
  }

  private boolean isSeparateWord(final char lastCharacter) {
    final String text = analysis.getText();
    return rules.words().contains(suffix)
        && (found.end() >= text.length() || SPACES.indexOf(text.charAt(found.end())) >= 0)
        && (lastCharacter == CLOSING_PARENTHESIS || isLatinLetter(lastCharacter));
  }

  private void addLastCharacterOutOfLink(final String text) {
    final char lastCharacter = lastCharacterInLink();
    if (text.length() > 1 && EXTRACTABLE_LAST_CHARACTERS.indexOf(lastCharacter) >= 0) {
      add(linkWithText(text.substring(0, text.length() - 1)) + lastCharacter + suffix, true);
    }
  }

  private String linkSource() {
    return analysis.getText().substring(link.begin(), link.end());
  }

  private char lastCharacterInLink() {
    return analysis.getText().charAt(link.textEnd() - 1);
  }

  private String linkWithText(final String text) {
    return InternalLinkBuilder.from(link)
        .withText(text)
        .withLinkTrail(analysis.getLinkTrail())
        .build();
  }

  private boolean isNaturalText(final String text) {
    return LinkTextMatch.isNaturalText(link.target(), text)
        || (link.anchor() != null
            && LinkTextMatch.isNaturalText(link.target() + ANCHOR + link.anchor(), text));
  }

  private boolean isSafelyFollowed() {
    final String text = analysis.getText();
    return found.end() >= text.length() || SAFE_FOLLOWERS.indexOf(text.charAt(found.end())) >= 0;
  }

  private static boolean isLatinLetter(final char character) {
    return Character.isLetter(character)
        && Character.UnicodeScript.of(character) == Character.UnicodeScript.LATIN;
  }

  private void add(final String text, final boolean automatic) {
    final boolean applied = automatic && automaticAvailable;
    if (replacements.putIfAbsent(text, applied) == null && applied) {
      automaticAvailable = false;
    }
  }

  private Stream<Suggestion> replacementSuggestions() {
    return replacements.entrySet().stream()
        .map(entry -> new Replacement(entry.getKey(), entry.getValue()));
  }

  private Stream<Suggestion> views() {
    if (suffix.isEmpty()) {
      return Stream.empty();
    }
    final Stream<String> targets =
        link.text() == null
            ? Stream.of(link.target(), link.target() + suffix)
            : Stream.of(link.target());
    return targets.flatMap(this::view);
  }

  private Stream<Suggestion> view(final String target) {
    return analysis
        .normalizeTitle(target, CommonNamespaces.MAIN.id)
        .<Suggestion>map(
            title ->
                new ExternalView(
                    GT._T("External Viewer") + " - " + target, TitleViews.url(analysis, title)))
        .stream();
  }
}
