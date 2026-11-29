package org.wpcleaner.api.analysis.comparison;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingMarkup;
import org.wpcleaner.api.analysis.formatting.FormattingType;

final class FormattingStructure {

  private static final Pattern EMPTY_FORMATTING = Pattern.compile("<([bi])></\\1>");
  private static final Pattern HTML_COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
  private static final Pattern HTML_TAG = Pattern.compile("<(/?)([a-zA-Z][a-zA-Z0-9]*)[^>]*>");
  private static final Pattern HTML_ENTITY =
      Pattern.compile("&(?:#(\\d+)|#[xX]([0-9a-fA-F]+)|([a-zA-Z]+));");
  private static final Map<String, String> NAMED_ENTITIES =
      Map.of("amp", "&", "apos", "'", "gt", ">", "lt", "<", "nbsp", " ", "quot", "\"");
  private static final Map<FormattingType, String> HTML_TAG_NAMES =
      Map.of(FormattingType.ITALIC, "i", FormattingType.BOLD, "b");
  private static final int HEXADECIMAL = 16;

  private FormattingStructure() {}

  static String fromHtml(final String html) {
    final String withoutComments = HTML_COMMENT.matcher(html).replaceAll("");
    final StringBuilder structure = new StringBuilder();
    final Matcher tag = HTML_TAG.matcher(withoutComments);
    int index = 0;
    while (tag.find()) {
      appendVisible(structure, decodeEntities(withoutComments.substring(index, tag.start())));
      final String name = tag.group(2).toLowerCase(Locale.ROOT);
      if (HTML_TAG_NAMES.containsValue(name)) {
        structure.append('<').append(tag.group(1)).append(name).append('>');
      }
      index = tag.end();
    }
    appendVisible(structure, decodeEntities(withoutComments.substring(index)));
    return removeEmptyFormattings(structure.toString());
  }

  static String fromAnalysis(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final boolean[] hidden = new boolean[text.length()];
    Stream.of(analysis.getComments(), analysis.getTags())
        .flatMap(List::stream)
        .forEach(element -> hide(hidden, element));
    final List<Token> tokens = new ArrayList<>();
    for (final FormattingElement formatting : analysis.getFormattings()) {
      final String name = HTML_TAG_NAMES.get(formatting.type());
      final FormattingMarkup opening = formatting.opening();
      hide(hidden, opening);
      tokens.add(new Token(opening.begin(), -opening.begin(), name, true));
      final FormattingMarkup closing = formatting.closing();
      if (closing == null) {
        tokens.add(new Token(formatting.end(), -opening.begin(), name, false));
      } else {
        hide(hidden, closing);
        tokens.add(new Token(closing.begin(), -opening.begin(), name, false));
      }
    }
    tokens.sort(Comparator.comparingInt(Token::position).thenComparingInt(Token::order));
    final StringBuilder structure = new StringBuilder();
    final Deque<String> openTags = new ArrayDeque<>();
    int tokenIndex = 0;
    for (int index = 0; index <= text.length(); index++) {
      while (tokenIndex < tokens.size() && tokens.get(tokenIndex).position() == index) {
        appendNested(structure, openTags, tokens.get(tokenIndex));
        tokenIndex++;
      }
      if (index < text.length() && !hidden[index]) {
        appendVisible(structure, text.substring(index, index + 1));
      }
    }
    return removeEmptyFormattings(structure.toString());
  }

  private static String removeEmptyFormattings(final String structure) {
    final String withoutEmptyFormattings = EMPTY_FORMATTING.matcher(structure).replaceAll("");
    if (withoutEmptyFormattings.equals(structure)) {
      return structure;
    }
    return removeEmptyFormattings(withoutEmptyFormattings);
  }

  private static void appendNested(
      final StringBuilder structure, final Deque<String> openTags, final Token token) {
    if (token.opening()) {
      openTag(structure, openTags, token.name());
      return;
    }
    final Deque<String> reopenedTags = new ArrayDeque<>();
    while (!openTags.isEmpty() && !openTags.peek().equals(token.name())) {
      final String crossingTag = openTags.pop();
      structure.append("</").append(crossingTag).append('>');
      reopenedTags.push(crossingTag);
    }
    if (!openTags.isEmpty()) {
      structure.append("</").append(openTags.pop()).append('>');
    }
    reopenedTags.forEach(reopenedTag -> openTag(structure, openTags, reopenedTag));
  }

  private static void openTag(
      final StringBuilder structure, final Deque<String> openTags, final String name) {
    structure.append('<').append(name).append('>');
    openTags.push(name);
  }

  private static void hide(final boolean[] hidden, final Element element) {
    for (int index = element.begin(); index < element.end(); index++) {
      hidden[index] = true;
    }
  }

  private static void appendVisible(final StringBuilder structure, final String text) {
    text.codePoints()
        .filter(codePoint -> Character.isLetterOrDigit(codePoint) || codePoint == '\'')
        .forEach(structure::appendCodePoint);
  }

  private static String decodeEntities(final String text) {
    return HTML_ENTITY
        .matcher(text)
        .replaceAll(
            entity -> {
              if (entity.group(1) != null) {
                return Matcher.quoteReplacement(
                    Character.toString(Integer.parseInt(entity.group(1))));
              }
              if (entity.group(2) != null) {
                return Matcher.quoteReplacement(
                    Character.toString(Integer.parseInt(entity.group(2), HEXADECIMAL)));
              }
              return Matcher.quoteReplacement(
                  NAMED_ENTITIES.getOrDefault(entity.group(3), entity.group()));
            });
  }

  private record Token(int position, int order, String name, boolean opening) {}
}
