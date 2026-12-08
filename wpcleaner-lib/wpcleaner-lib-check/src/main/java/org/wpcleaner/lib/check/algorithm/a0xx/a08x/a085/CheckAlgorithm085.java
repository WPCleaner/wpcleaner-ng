package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a085;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm085 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 85;
  private static final Set<String> CHECKED_TAGS =
      Stream.of(
              HtmlTagType.CENTER,
              HtmlTagType.DIV,
              HtmlTagType.SPAN,
              HtmlTagType.SUP,
              WikiTagType.GALLERY,
              WikiTagType.INCLUDEONLY,
              WikiTagType.NOINCLUDE)
          .map(TagType::getNormalizedName)
          .collect(Collectors.toUnmodifiableSet());
  private static final Set<String> UNSAFE_TAGS =
      Set.of(
          WikiTagType.INCLUDEONLY.getNormalizedName(), WikiTagType.NOINCLUDE.getNormalizedName());
  private static final String HTML_SPACE = "&#x20;";
  private static final String SPECIAL_CHARACTERS = "{}[]";
  private static final String ATTRIBUTE_CLASS = "class";
  private static final String ATTRIBUTE_CONTENTEDITABLE = "contenteditable";
  private static final String ATTRIBUTE_ID = "id";
  private static final String ATTRIBUTE_STYLE = "style";
  private static final String CLASS_ANCHOR = "anchor";
  private static final String PROPERTY_CLEAR = "clear";
  private static final char NEW_LINE = '\n';
  private static final char COMMENT_START = '<';
  private static final char PROPERTY_SEPARATOR = ':';
  private static final String DECLARATION_SEPARATOR = ";";
  private static final String CLASS_SEPARATOR = "\\s+";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final boolean automaticAllowed =
        analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id;
    return analysis.getCompleteTags().stream()
        .filter(tag -> CHECKED_TAGS.contains(tag.startTag().normalizedName()))
        .flatMap(tag -> analyzeTag(analysis, tag, automaticAllowed).stream())
        .toList();
  }

  private static Optional<CheckError> analyzeTag(
      final PageAnalysis analysis, final CompleteTagElement tag, final boolean automaticAllowed) {
    final Content content = findContent(analysis, tag);
    final Attributes attributes = checkAttributes(tag);
    if (content == Content.FILLED || attributes == Attributes.IGNORED) {
      return Optional.empty();
    }
    final String text = analysis.getText();
    final boolean automatic =
        automaticAllowed
            && content == Content.BLANK
            && attributes == Attributes.SAFE
            && !isBetweenSpecialCharacters(text, tag)
            && !UNSAFE_TAGS.contains(tag.startTag().normalizedName());
    return Optional.of(createError(text, tag, automatic));
  }

  private static Content findContent(final PageAnalysis analysis, final CompleteTagElement tag) {
    final String text = analysis.getText();
    final int contentEnd = tag.endTag().begin();
    Content content = Content.BLANK;
    int index = tag.startTag().end();
    while (index < contentEnd) {
      final char character = text.charAt(index);
      if (Character.isWhitespace(character)) {
        index++;
      } else if (text.startsWith(HTML_SPACE, index)) {
        index += HTML_SPACE.length();
      } else if (character == COMMENT_START) {
        final Optional<CommentElement> comment = findCommentAt(analysis, index);
        if (comment.isEmpty()) {
          return Content.FILLED;
        }
        content = Content.COMMENTED;
        index = comment.get().end();
      } else {
        return Content.FILLED;
      }
    }
    return content;
  }

  private static Optional<CommentElement> findCommentAt(
      final PageAnalysis analysis, final int index) {
    return analysis.getComments().stream().filter(comment -> comment.begin() == index).findFirst();
  }

  private static Attributes checkAttributes(final CompleteTagElement tag) {
    final List<TagAttribute> attributes = tag.startTag().attributes();
    if (attributes.isEmpty()) {
      return Attributes.SAFE;
    }
    final String name = tag.startTag().normalizedName();
    if (HtmlTagType.SPAN.getNormalizedName().equals(name)) {
      return checkSpanAttributes(attributes);
    }
    if (HtmlTagType.DIV.getNormalizedName().equals(name)) {
      return checkDivAttributes(attributes);
    }
    return Attributes.UNSAFE;
  }

  private static Attributes checkSpanAttributes(final List<TagAttribute> attributes) {
    final boolean anchor =
        findAttributeValues(attributes, ATTRIBUTE_CLASS)
            .flatMap(value -> Stream.of(value.split(CLASS_SEPARATOR)))
            .anyMatch(CLASS_ANCHOR::equals);
    if (anchor) {
      return Attributes.IGNORED;
    }
    return attributes.stream().allMatch(attribute -> hasName(attribute, ATTRIBUTE_CONTENTEDITABLE))
        ? Attributes.SAFE
        : Attributes.UNSAFE;
  }

  private static Attributes checkDivAttributes(final List<TagAttribute> attributes) {
    final boolean onlyId = attributes.size() == 1 && hasName(attributes.getFirst(), ATTRIBUTE_ID);
    final boolean clear =
        findAttributeValues(attributes, ATTRIBUTE_STYLE)
            .flatMap(value -> Stream.of(value.split(DECLARATION_SEPARATOR)))
            .anyMatch(CheckAlgorithm085::isClearProperty);
    return onlyId || clear ? Attributes.IGNORED : Attributes.UNSAFE;
  }

  private static boolean isClearProperty(final String declaration) {
    final int separator = declaration.indexOf(PROPERTY_SEPARATOR);
    return separator > 0
        && PROPERTY_CLEAR.equalsIgnoreCase(declaration.substring(0, separator).trim());
  }

  private static Stream<String> findAttributeValues(
      final List<TagAttribute> attributes, final String name) {
    return attributes.stream()
        .filter(attribute -> hasName(attribute, name))
        .map(TagAttribute::value)
        .filter(Objects::nonNull);
  }

  private static boolean hasName(final TagAttribute attribute, final String name) {
    return name.equals(attribute.name().toLowerCase(Locale.ROOT));
  }

  private static boolean isBetweenSpecialCharacters(
      final String text, final CompleteTagElement tag) {
    if (tag.begin() == 0 || tag.end() >= text.length()) {
      return false;
    }
    final char previous = text.charAt(tag.begin() - 1);
    return previous == text.charAt(tag.end()) && SPECIAL_CHARACTERS.indexOf(previous) >= 0;
  }

  private static CheckError createError(
      final String text, final CompleteTagElement tag, final boolean automatic) {
    final String content = text.substring(tag.startTag().end(), tag.endTag().begin());
    if (tag.end() < text.length() && text.charAt(tag.end()) != NEW_LINE) {
      return createError(tag.begin(), tag.end(), content, automatic);
    }
    final int newLinesBefore = tag.begin() - skipNewLinesBefore(text, tag.begin());
    final int newLinesAfter = skipNewLinesAfter(text, tag.end()) - tag.end();
    final int newLineCount =
        newLinesBefore
            + newLinesAfter
            + (tag.begin() == newLinesBefore ? 2 : 0)
            + (tag.end() + newLinesAfter == text.length() ? 1 : 0);
    final int removedBefore = Math.clamp(newLineCount - 2, 0, newLinesBefore);
    final int removedAfter = Math.clamp(newLineCount - 2 - removedBefore, 0, newLinesAfter);
    return createError(
        tag.begin() - removedBefore,
        tag.end() + removedAfter,
        newLineCount > 1 ? content.strip() : content,
        automatic);
  }

  private static CheckError createError(
      final int begin, final int end, final String content, final boolean automatic) {
    final List<Replacement> replacements =
        content.isEmpty()
            ? List.of(new Replacement("", automatic))
            : List.of(new Replacement(content, automatic), new Replacement("", false));
    return new CheckError(ALGORITHM_NUMBER, begin, end, replacements);
  }

  private static int skipNewLinesBefore(final String text, final int index) {
    int begin = index;
    while (begin > 0 && text.charAt(begin - 1) == NEW_LINE) {
      begin--;
    }
    return begin;
  }

  private static int skipNewLinesAfter(final String text, final int index) {
    int end = index;
    while (end < text.length() && text.charAt(end) == NEW_LINE) {
      end++;
    }
    return end;
  }

  private enum Content {
    BLANK,
    COMMENTED,
    FILLED
  }

  private enum Attributes {
    SAFE,
    UNSAFE,
    IGNORED
  }
}
