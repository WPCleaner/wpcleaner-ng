package org.wpcleaner.lib.check.algorithm.html;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

public record HtmlNamedEntity(int begin, int end, HtmlCharacter character) {

  private static final char AMPERSAND = '&';
  private static final char SEMICOLON = ';';
  private static final PageAnalysisCacheKey<TextExclusions> CACHED_EXCLUSIONS =
      new PageAnalysisCacheKey<>(HtmlNamedEntity::createExclusions);

  public static List<HtmlNamedEntity> findWithSemicolon(
      final PageAnalysis analysis, final HtmlEntityNames names) {
    final String text = analysis.getText();
    return find(
        analysis,
        ampersand -> {
          final int nameBegin = ampersand + 1;
          final int searchEnd = Math.min(text.length(), nameBegin + names.longestName() + 1);
          for (int semicolon = nameBegin; semicolon < searchEnd; semicolon++) {
            if (text.charAt(semicolon) == SEMICOLON) {
              final int entityEnd = semicolon + 1;
              return names
                  .find(text.substring(nameBegin, semicolon))
                  .map(character -> new HtmlNamedEntity(ampersand, entityEnd, character));
            }
          }
          return Optional.empty();
        });
  }

  public static List<HtmlNamedEntity> findWithoutSemicolon(
      final PageAnalysis analysis, final HtmlEntityNames names) {
    final String text = analysis.getText();
    return find(
        analysis,
        ampersand -> {
          final int nameBegin = ampersand + 1;
          for (int nameEnd = Math.min(text.length(), nameBegin + names.longestName());
              nameEnd > nameBegin;
              nameEnd--) {
            final Optional<HtmlCharacter> character =
                names.find(text.substring(nameBegin, nameEnd));
            if (character.isPresent()) {
              return isAt(text, nameEnd, SEMICOLON)
                  ? Optional.empty()
                  : Optional.of(new HtmlNamedEntity(ampersand, nameEnd, character.get()));
            }
          }
          return Optional.empty();
        });
  }

  private static List<HtmlNamedEntity> find(
      final PageAnalysis analysis, final EntityFinder finder) {
    final String text = analysis.getText();
    final int firstAmpersand = text.indexOf(AMPERSAND);
    if (firstAmpersand < 0) {
      return List.of();
    }
    final TextExclusions exclusions = analysis.getCached(CACHED_EXCLUSIONS);
    final List<HtmlNamedEntity> entities = new ArrayList<>();
    for (int ampersand = firstAmpersand;
        ampersand >= 0;
        ampersand = text.indexOf(AMPERSAND, ampersand + 1)) {
      if (!exclusions.contains(ampersand)) {
        finder.findAt(ampersand).ifPresent(entities::add);
      }
    }
    return List.copyOf(entities);
  }

  private static boolean isAt(final String text, final int index, final char character) {
    return index < text.length() && text.charAt(index) == character;
  }

  private static TextExclusions createExclusions(final PageAnalysis analysis) {
    return new TextExclusions(
        Stream.of(
                analysis.getComments().stream()
                    .map(comment -> new TextExclusions.Area(comment.begin(), comment.end())),
                analysis.getCompleteTags().stream()
                    .filter(HtmlNamedEntity::isSourceCode)
                    .map(TextExclusions.Area::inside),
                analysis.getExternalLinks().stream().map(HtmlNamedEntity::urlArea))
            .flatMap(areas -> areas)
            .toList());
  }

  private static boolean isSourceCode(final CompleteTagElement tag) {
    return tag.startTag()
        .type()
        .filter(type -> type == WikiTagType.SOURCE || type == WikiTagType.SYNTAXHIGHLIGHT)
        .isPresent();
  }

  private static TextExclusions.Area urlArea(final ExternalLinkElement link) {
    final String linkText = link.text();
    return new TextExclusions.Area(
        link.begin(),
        link.bracketed() && linkText != null ? link.end() - 1 - linkText.length() : link.end());
  }

  @FunctionalInterface
  private interface EntityFinder {

    Optional<HtmlNamedEntity> findAt(int ampersand);
  }
}
