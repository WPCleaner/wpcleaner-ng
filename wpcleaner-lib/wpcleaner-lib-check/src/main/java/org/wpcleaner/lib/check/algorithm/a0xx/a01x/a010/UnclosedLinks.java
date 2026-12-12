package org.wpcleaner.lib.check.algorithm.a0xx.a01x.a010;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SquareBracketElements;
import org.wpcleaner.lib.check.algorithm.TextExclusions;
import org.wpcleaner.lib.check.algorithm.TitleTemplateLinks;

record UnclosedLinks(
    PageAnalysis analysis, TextExclusions exclusions, TitleTemplateLinks titleTemplateLinks) {

  private static final String LINK_START = "[[";
  private static final String LINK_END = "]]";
  private static final String TEMPLATE_START = "{{";
  private static final String TEMPLATE_END = "}}";
  private static final char CURLY_CLOSE = '}';
  private static final char LINE_END = '\n';
  private static final char NAMESPACE_SEPARATOR = ':';
  private static final char PIPE = '|';
  private static final String LINK_BREAKERS = "\n[{";
  private static final String LINK_ENDS = "]}";
  private static final String IMAGE_LINK = "img_link";
  private static final String DEFAULT_IMAGE_LINK = "link=$1";
  private static final String MAGIC_WORD_VALUE = "$1";

  List<CheckError> analyze(final int algorithm) {
    final String text = analysis.getText();
    final Map<Integer, Element> elements = findSquareBracketElements();
    final Set<Integer> externalLinkBegins =
        analysis.getExternalLinks().stream()
            .map(ExternalLinkElement::begin)
            .collect(Collectors.toSet());
    final List<CompleteTagElement> ignoredAreas = findIgnoredAreas();
    final Map<Integer, InternalLinkElement> invalidLinks =
        analysis.getInternalLinks().stream()
            .filter(SquareBracketElements::hasInvalidTitle)
            .collect(Collectors.toMap(InternalLinkElement::begin, link -> link));
    final List<CheckError> errors = new ArrayList<>();
    int index = text.indexOf(LINK_START);
    while (index >= 0) {
      final int bracketsEnd = SingleBrackets.skipForward(text, index, SingleBrackets.OPEN);
      int nextIndex = index + LINK_START.length();
      if (!elements.containsKey(index)
          && !externalLinkBegins.contains(bracketsEnd - 1)
          && !exclusions.contains(index)
          && !isInsideOne(ignoredAreas, index)) {
        if (titleTemplateLinks.byBegin().containsKey(index)) {
          errors.add(
              titleTemplateLinks
                  .byBegin()
                  .get(index)
                  .createFalsePositive(algorithm, index, index + LINK_START.length()));
        } else if (invalidLinks.containsKey(index)) {
          final CheckError error = createInvalidLinkError(algorithm, invalidLinks.get(index));
          errors.add(error);
          nextIndex = error.end();
        } else if (!isClosed(index, bracketsEnd)) {
          final CheckError error = createError(algorithm, index, bracketsEnd, elements);
          errors.add(error);
          nextIndex = error.end();
        }
      }
      index = text.indexOf(LINK_START, nextIndex);
    }
    return errors;
  }

  private CheckError createInvalidLinkError(final int algorithm, final InternalLinkElement link) {
    return SquareBracketElements.replaceCurlyBracketByPipe(analysis.getText(), link)
        .map(
            replacement ->
                new CheckError(
                    algorithm,
                    link.begin(),
                    link.end(),
                    List.of(new Replacement(replacement, false))))
        .orElseGet(
            () ->
                new CheckError(
                    algorithm, link.begin(), link.begin() + LINK_START.length(), List.of()));
  }

  private boolean isClosed(final int begin, final int bracketsEnd) {
    final String text = analysis.getText();
    return bracketsEnd - begin == LINK_START.length()
        && text.startsWith(
            LINK_END, indexOfAny(text, bracketsEnd, LINK_BREAKERS + SingleBrackets.CLOSE));
  }

  private Map<Integer, Element> findSquareBracketElements() {
    return SquareBracketElements.of(analysis).stream()
        .collect(Collectors.toMap(Element::begin, element -> element, (first, _) -> first));
  }

  private List<CompleteTagElement> findIgnoredAreas() {
    return analysis.getCompleteTags().stream().filter(UnclosedLinks::isCode).toList();
  }

  private static boolean isCode(final CompleteTagElement tag) {
    return HtmlTagType.CODE.getNormalizedName().equals(tag.startTag().normalizedName());
  }

  private static boolean isInsideOne(final List<CompleteTagElement> areas, final int index) {
    return areas.stream().anyMatch(area -> area.begin() <= index && index < area.end());
  }

  private CheckError createError(
      final int algorithm,
      final int begin,
      final int bracketsEnd,
      final Map<Integer, Element> elements) {
    final String text = analysis.getText();
    if (bracketsEnd - begin > LINK_START.length()) {
      return createExtraBracketsError(
          algorithm, begin, bracketsEnd, elements.get(bracketsEnd - LINK_START.length()));
    }
    final int breaker = indexOfAny(text, bracketsEnd, LINK_BREAKERS + LINK_ENDS);
    if (elements.get(breaker) instanceof final ImageElement image) {
      final Optional<CheckError> imageError =
          createImageInLinkError(algorithm, begin, bracketsEnd, image);
      if (imageError.isPresent()) {
        return imageError.get();
      }
    }
    if (breaker >= text.length() || LINK_ENDS.indexOf(text.charAt(breaker)) < 0) {
      return new CheckError(algorithm, begin, bracketsEnd, List.of());
    }
    if (text.charAt(breaker) == CURLY_CLOSE) {
      final int end = Math.min(breaker + TEMPLATE_END.length(), text.length());
      return new CheckError(
          algorithm,
          begin,
          text.charAt(end - 1) == CURLY_CLOSE ? end : breaker + 1,
          List.of(
              new Replacement(text.substring(begin, breaker) + LINK_END, false),
              new Replacement(
                  TEMPLATE_START + text.substring(bracketsEnd, breaker) + TEMPLATE_END, false)));
    }
    return createSingleBracketError(algorithm, begin, breaker);
  }

  private Optional<CheckError> createImageInLinkError(
      final int algorithm, final int begin, final int bracketsEnd, final ImageElement image) {
    final String text = analysis.getText();
    final int pipe = text.indexOf(PIPE, bracketsEnd, image.begin());
    if (pipe < 0
        || !text.substring(pipe + 1, image.begin()).isBlank()
        || !text.startsWith(LINK_END, image.end())
        || image.findParameter(IMAGE_LINK).isPresent()) {
      return Optional.empty();
    }
    final String target = text.substring(bracketsEnd, pipe).trim();
    if (target.isEmpty()) {
      return Optional.empty();
    }
    final String imageLink =
        analysis
            .getMagicWord(IMAGE_LINK)
            .flatMap(magicWord -> magicWord.aliases().stream().findFirst())
            .orElse(DEFAULT_IMAGE_LINK)
            .replace(MAGIC_WORD_VALUE, target);
    return Optional.of(
        new CheckError(
            algorithm,
            begin,
            image.end() + LINK_END.length(),
            List.of(
                new Replacement(
                    text.substring(image.begin(), image.end() - LINK_END.length())
                        + PIPE
                        + imageLink
                        + LINK_END,
                    false))));
  }

  private CheckError createExtraBracketsError(
      final int algorithm,
      final int begin,
      final int bracketsEnd,
      @Nullable final Element element) {
    final String text = analysis.getText();
    if (element == null) {
      return new CheckError(
          algorithm, begin, bracketsEnd, List.of(new Replacement(LINK_START, false)));
    }
    final int elementEnd = SingleBrackets.skipForward(text, element.end(), SingleBrackets.CLOSE);
    final Optional<Integer> strayLinkEnd =
        elementEnd == element.end() ? findLinkEndAfter(element) : Optional.empty();
    if (strayLinkEnd.isPresent()
        && bracketsEnd - begin == 2 * LINK_START.length()
        && element instanceof final ImageElement image
        && isAt(text, image.end(), PIPE)) {
      return createNestedImageError(algorithm, begin, image, strayLinkEnd.get());
    }
    return new CheckError(
        algorithm,
        begin,
        elementEnd,
        List.of(
            new Replacement(
                text.substring(element.begin(), element.end()),
                GT._T("Remove surrounding brackets"),
                isArticle() && strayLinkEnd.isEmpty())));
  }

  private Optional<Integer> findLinkEndAfter(final Element element) {
    final String text = analysis.getText();
    final int breaker = indexOfAny(text, element.end(), LINK_BREAKERS + SingleBrackets.CLOSE);
    return text.startsWith(LINK_END, breaker)
        ? Optional.of(breaker + LINK_END.length())
        : Optional.empty();
  }

  private CheckError createNestedImageError(
      final int algorithm, final int begin, final ImageElement image, final int linkEnd) {
    final String text = analysis.getText();
    final int imagePipe = text.indexOf(PIPE, image.begin(), image.end());
    final String imageTarget =
        text.substring(image.begin(), imagePipe < 0 ? image.end() - LINK_END.length() : imagePipe);
    return new CheckError(
        algorithm,
        begin,
        linkEnd,
        List.of(
            new Replacement(imageTarget + text.substring(image.end(), linkEnd), false),
            new Replacement(text.substring(image.begin(), image.end()), false)));
  }

  private static boolean isAt(final String text, final int index, final char character) {
    return index >= 0 && index < text.length() && text.charAt(index) == character;
  }

  private CheckError createSingleBracketError(
      final int algorithm, final int begin, final int firstClose) {
    final String text = analysis.getText();
    final String unclosedLink = text.substring(begin, firstClose);
    final int secondClose = indexOfAny(text, firstClose + 1, LINK_BREAKERS + SingleBrackets.CLOSE);
    if (secondClose >= text.length() || text.charAt(secondClose) != SingleBrackets.CLOSE) {
      return new CheckError(
          algorithm,
          begin,
          firstClose + 1,
          List.of(new Replacement(unclosedLink + LINK_END, isAutomatic(begin, firstClose))));
    }
    final String suffix = text.substring(firstClose + 1, secondClose);
    return new CheckError(
        algorithm,
        begin,
        secondClose + 1,
        List.of(
            new Replacement(unclosedLink + LINK_END + suffix, false),
            new Replacement(unclosedLink + suffix + LINK_END, false)));
  }

  private boolean isAutomatic(final int begin, final int firstClose) {
    final String text = analysis.getText();
    final int pipe = text.indexOf(PIPE, begin, firstClose);
    final String target = text.substring(begin + LINK_START.length(), pipe < 0 ? firstClose : pipe);
    return isArticle()
        && (begin == 0 || text.charAt(begin - 1) == LINE_END)
        && (firstClose + 1 == text.length() || text.charAt(firstClose + 1) == LINE_END)
        && target.indexOf(NAMESPACE_SEPARATOR) > 0
        && analysis
            .normalizeTitle(target, CommonNamespaces.MAIN.id)
            .filter(title -> title.namespace() == CommonNamespaces.CATEGORY.id)
            .isPresent();
  }

  private boolean isArticle() {
    return analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id;
  }

  private static int indexOfAny(final String text, final int from, final String characters) {
    int index = from;
    while (index < text.length() && characters.indexOf(text.charAt(index)) < 0) {
      index++;
    }
    return index;
  }
}
