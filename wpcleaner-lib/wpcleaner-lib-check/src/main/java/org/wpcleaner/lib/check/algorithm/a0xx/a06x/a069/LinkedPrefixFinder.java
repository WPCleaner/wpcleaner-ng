package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.isbn.IsbnElement;

final class LinkedPrefixFinder {

  private static final Map<String, String> EXTRA_PREFIXES =
      Map.of(IsbnValues.PREFIX, "", "(" + IsbnValues.PREFIX, "(");
  private static final String SPACES = "  ";
  private static final List<String> FIRST_SEPARATORS = List.of("&nbsp;", "&#x20;");
  private static final char LINK_BEGIN = '[';
  private static final char SPACE = ' ';
  private static final String CX2_TARGET = "ISBN (identifier)";
  private static final String FIRST_PARAMETER = "1";
  private static final List<String> TAGS_IN_NOWIKI = List.of("<bdi>");

  private final PageAnalysis analysis;
  private final String text;
  private final List<UseTemplate> useTemplates;

  LinkedPrefixFinder(final PageAnalysis analysis, final List<UseTemplate> useTemplates) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.useTemplates = List.copyOf(useTemplates);
  }

  Optional<CheckError> find(final InternalLinkElement link, final int algorithm) {
    final String extraPrefix = EXTRA_PREFIXES.get(link.displayedText().trim());
    if (extraPrefix == null) {
      return Optional.empty();
    }
    final int valueBegin = skipSeparators(link.end());
    if (valueBegin >= text.length()) {
      return Optional.empty();
    }
    final Optional<InternalLinkElement> nextLink =
        text.charAt(valueBegin) == LINK_BEGIN
            ? Innermost.findBeginningAt(analysis.getInternalLinks(), valueBegin)
            : Optional.empty();
    final Optional<ExternalLinkElement> nextExternalLink =
        text.charAt(valueBegin) == LINK_BEGIN && nextLink.isEmpty()
            ? Innermost.findBeginningAt(analysis.getExternalLinks(), valueBegin)
            : Optional.empty();
    final int firstCharacter =
        skipTags(
            nextLink
                .map(LinkedPrefixFinder::textBegin)
                .or(() -> nextExternalLink.map(LinkedPrefixFinder::textBegin))
                .orElse(valueBegin));
    if (firstCharacter >= text.length()
        || IsbnElement.POSSIBLE_CHARACTERS.indexOf(text.charAt(firstCharacter)) < 0) {
      return Optional.empty();
    }
    final int end =
        nextLink
            .map(Element::end)
            .or(() -> nextExternalLink.map(Element::end))
            .orElseGet(() -> skipIsbnCharacters(firstCharacter));
    final String value =
        nextLink
            .map(InternalLinkElement::displayedText)
            .or(() -> nextExternalLink.map(LinkedPrefixFinder::displayedText))
            .orElseGet(() -> text.substring(valueBegin, end));
    if (isDuplicatedTemplate(link, value)) {
      return Optional.of(
          new CheckError(algorithm, link.begin(), end, List.of(new Replacement("", true))));
    }
    return Optional.of(createError(algorithm, link.begin(), end, extraPrefix, value));
  }

  private int skipSeparators(final int begin) {
    int index = begin;
    boolean skipped = true;
    while (skipped && index < text.length()) {
      skipped = false;
      if (SPACES.indexOf(text.charAt(index)) >= 0) {
        index++;
        skipped = true;
      } else {
        for (final String separator : FIRST_SEPARATORS) {
          if (text.startsWith(separator, index)) {
            index += separator.length();
            skipped = true;
          }
        }
      }
    }
    return index;
  }

  private static int textBegin(final InternalLinkElement link) {
    return link.end() - 2 - link.displayedText().length();
  }

  private static int textBegin(final ExternalLinkElement link) {
    final String linkText = link.text();
    return linkText == null ? link.begin() + 1 : link.end() - 1 - linkText.length();
  }

  private static String displayedText(final ExternalLinkElement link) {
    final String linkText = link.text();
    return linkText == null ? link.target() : linkText;
  }

  private int skipTags(final int begin) {
    int index = begin;
    Optional<Integer> tagEnd = findTagEnd(index);
    while (tagEnd.isPresent()) {
      index = tagEnd.get();
      tagEnd = findTagEnd(index);
    }
    return index;
  }

  private Optional<Integer> findTagEnd(final int index) {
    return Innermost.findBeginningAt(analysis.getTags(), index)
        .map(Element::end)
        .or(() -> findTagInNowikiEnd(index));
  }

  private Optional<Integer> findTagInNowikiEnd(final int index) {
    return TAGS_IN_NOWIKI.stream()
        .filter(tag -> text.startsWith(tag, index) && isInNowiki(index))
        .map(tag -> index + tag.length())
        .findFirst();
  }

  private boolean isInNowiki(final int index) {
    return analysis.getCompleteTags().stream()
        .filter(tag -> tag.startTag().type().filter(WikiTagType.NOWIKI::equals).isPresent())
        .anyMatch(tag -> tag.startTag().end() <= index && index < tag.endTag().begin());
  }

  private int skipIsbnCharacters(final int begin) {
    int index = begin;
    while (index < text.length()
        && (IsbnElement.POSSIBLE_CHARACTERS.indexOf(text.charAt(index)) >= 0
            || IsbnElement.EXTRA_CHARACTERS.indexOf(text.charAt(index)) >= 0)) {
      index++;
    }
    while (index > begin && SPACES.indexOf(text.charAt(index - 1)) >= 0) {
      index--;
    }
    return index;
  }

  private boolean isDuplicatedTemplate(final InternalLinkElement link, final String value) {
    if (!CX2_TARGET.equals(link.target())) {
      return false;
    }
    int previous = link.begin();
    while (previous > 0 && text.charAt(previous - 1) == SPACE) {
      previous--;
    }
    final int templateEnd = previous;
    return Innermost.find(analysis.getTemplates(), templateEnd - 1)
        .filter(template -> template.end() == templateEnd)
        .filter(template -> IsbnValues.PREFIX.equals(template.name().trim()))
        .filter(template -> value.equals(firstParameterValue(template)))
        .isPresent();
  }

  private static String firstParameterValue(final TemplateElement template) {
    return template.parameters().isEmpty() ? "" : template.parameters().getFirst().value().trim();
  }

  private CheckError createError(
      final int algorithm,
      final int begin,
      final int end,
      final String extraPrefix,
      final String value) {
    final Optional<CheckError> templateError =
        IsbnValues.isValid(value)
                && IsbnValues.hasOnlyIsbnCharacters(value)
                && extraPrefix.isEmpty()
            ? createTemplateError(algorithm, IsbnExtension.of(analysis, begin, end), value)
            : Optional.empty();
    return templateError.orElseGet(
        () ->
            new CheckError(
                algorithm,
                begin,
                end,
                List.of(
                    new Replacement(extraPrefix + IsbnValues.PREFIX_WITH_SPACE + value, false))));
  }

  private Optional<CheckError> createTemplateError(
      final int algorithm, final IsbnExtension extension, final String value) {
    if (!extension.isSymmetric()) {
      return Optional.empty();
    }
    return useTemplates.stream()
        .filter(extension::matches)
        .findFirst()
        .map(
            useTemplate ->
                new CheckError(
                    algorithm,
                    extension.begin(),
                    extension.end(),
                    List.of(
                        new Replacement(
                            TemplateBuilder.from(useTemplate.template())
                                    .withParameter(FIRST_PARAMETER, value)
                                    .build()
                                + extension.textAfter(),
                            true))));
  }
}
