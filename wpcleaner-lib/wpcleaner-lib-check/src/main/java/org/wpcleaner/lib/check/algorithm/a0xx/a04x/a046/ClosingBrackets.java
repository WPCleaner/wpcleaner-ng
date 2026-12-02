package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a046;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.IgnoredAreas;
import org.wpcleaner.lib.check.algorithm.SquareBracketElements;

record ClosingBrackets(
    PageAnalysis analysis,
    IgnoredAreas ignoredAreas,
    List<Element> squareBracketElements,
    Set<Integer> squareBracketEnds,
    Set<Integer> squareBracketBegins,
    List<CompleteTagElement> galleries,
    List<CompleteTagElement> references) {

  private static final String TEMPLATE_START = "{{";
  private static final String TEMPLATE_END = "}}";
  private static final char SQUARE_OPEN = '[';
  private static final char SQUARE_CLOSE = ']';
  private static final char CURLY_OPEN = '{';
  private static final char CURLY_CLOSE = '}';
  private static final char LINE_END = '\n';

  ClosingBrackets {
    squareBracketElements = List.copyOf(squareBracketElements);
    squareBracketEnds = Set.copyOf(squareBracketEnds);
    squareBracketBegins = Set.copyOf(squareBracketBegins);
    galleries = List.copyOf(galleries);
    references = List.copyOf(references);
  }

  static ClosingBrackets of(final PageAnalysis analysis, final IgnoredAreas ignoredAreas) {
    final List<Element> squareBracketElements = SquareBracketElements.of(analysis);
    return new ClosingBrackets(
        analysis,
        ignoredAreas,
        squareBracketElements,
        squareBracketElements.stream().map(Element::end).collect(Collectors.toSet()),
        squareBracketElements.stream().map(Element::begin).collect(Collectors.toSet()),
        findCompleteTags(analysis, WikiTagType.GALLERY),
        findCompleteTags(analysis, WikiTagType.REF));
  }

  private static List<CompleteTagElement> findCompleteTags(
      final PageAnalysis analysis, final WikiTagType type) {
    return analysis.getCompleteTags().stream()
        .filter(tag -> type.getNormalizedName().equals(tag.startTag().normalizedName()))
        .toList();
  }

  boolean isIgnored(final int index) {
    return squareBracketEnds.contains(index + CheckAlgorithm046.LINK_END.length())
        || squareBracketEnds.contains(index + CheckAlgorithm046.LINK_END.length() + 1)
        || ignoredAreas.contains(index)
        || findExternalLink(index)
            .filter(link -> isAt(analysis.getText(), link.begin() - 1, SQUARE_OPEN))
            .isPresent();
  }

  CheckError createError(final int index) {
    return findExternalLink(index)
        .map(link -> createExternalLinkError(index, link))
        .or(() -> createPipeError(index))
        .or(() -> createOpeningError(index))
        .orElseGet(() -> createDeletionError(index));
  }

  private Optional<CheckError> createPipeError(final int index) {
    final String text = analysis.getText();
    return analysis.getInternalLinks().stream()
        .filter(link -> link.end() == index + CheckAlgorithm046.LINK_END.length())
        .findFirst()
        .flatMap(
            link ->
                SquareBracketElements.replaceCurlyBracketByPipe(text, link)
                    .map(
                        replacement ->
                            new CheckError(
                                CheckAlgorithm046.ALGORITHM_NUMBER,
                                link.begin(),
                                link.end(),
                                List.of(new Replacement(replacement, false)))));
  }

  private Optional<ExternalLinkElement> findExternalLink(final int index) {
    return analysis.getExternalLinks().stream()
        .filter(ExternalLinkElement::bracketed)
        .filter(link -> link.end() == index + 1)
        .findFirst();
  }

  private CheckError createExternalLinkError(final int index, final ExternalLinkElement link) {
    final String text = analysis.getText();
    final boolean automatic =
        isArticle()
            && text.indexOf(SQUARE_OPEN, link.begin() + 1, index) < 0
            && !hasUnmatchedSingleBracketBefore(link.begin());
    return new CheckError(
        CheckAlgorithm046.ALGORITHM_NUMBER,
        index,
        index + CheckAlgorithm046.LINK_END.length(),
        List.of(new Replacement(String.valueOf(SQUARE_CLOSE), automatic)));
  }

  private boolean hasUnmatchedSingleBracketBefore(final int begin) {
    final String text = analysis.getText();
    final List<Element> linkElements =
        Stream.concat(squareBracketElements.stream(), analysis.getExternalLinks().stream())
            .toList();
    for (int index = begin - 1; index >= 0 && text.charAt(index) != LINE_END; index--) {
      final int position = index;
      if (text.charAt(position) == SQUARE_OPEN
          && linkElements.stream()
              .noneMatch(element -> element.begin() <= position && position < element.end())) {
        return true;
      }
    }
    return false;
  }

  private Optional<CheckError> createOpeningError(final int index) {
    final String text = analysis.getText();
    final int minBegin = findMinBegin(index);
    for (int position = index - 1; position >= minBegin; position--) {
      final char character = text.charAt(position);
      if (character == LINE_END || character == SQUARE_CLOSE || character == CURLY_CLOSE) {
        return Optional.empty();
      }
      if (character == SQUARE_OPEN && isAt(text, position - 1, SQUARE_OPEN)) {
        return Optional.empty();
      }
      if (character == SQUARE_OPEN) {
        return Optional.of(createSingleSquareError(position, index));
      }
      if (character == CURLY_OPEN) {
        return Optional.of(createCurlyError(position, index));
      }
    }
    return Optional.empty();
  }

  private int findMinBegin(final int index) {
    return references.stream()
        .filter(reference -> reference.startTag().end() <= index)
        .filter(reference -> index < reference.endTag().begin())
        .map(reference -> reference.startTag().end())
        .reduce(0, Math::max);
  }

  private CheckError createSingleSquareError(final int open, final int index) {
    final String text = analysis.getText();
    final int end = index + CheckAlgorithm046.LINK_END.length();
    return new CheckError(
        CheckAlgorithm046.ALGORITHM_NUMBER,
        open,
        end,
        List.of(new Replacement(SQUARE_OPEN + text.substring(open, end), false)));
  }

  private CheckError createCurlyError(final int open, final int index) {
    final String text = analysis.getText();
    final int begin = isAt(text, open - 1, CURLY_OPEN) ? open - 1 : open;
    final String content = text.substring(open + 1, index);
    return new CheckError(
        CheckAlgorithm046.ALGORITHM_NUMBER,
        begin,
        index + CheckAlgorithm046.LINK_END.length(),
        List.of(
            new Replacement(
                CheckAlgorithm046.LINK_START + content + CheckAlgorithm046.LINK_END, false),
            new Replacement(TEMPLATE_START + content + TEMPLATE_END, false)));
  }

  private CheckError createDeletionError(final int index) {
    final boolean automatic =
        isArticle()
            && (isAfterLinkOrCategory(index) || isGalleryLineEnd(index))
            && !hasUnmatchedOpeningBracketsBefore(index);
    return new CheckError(
        CheckAlgorithm046.ALGORITHM_NUMBER,
        index,
        index + CheckAlgorithm046.LINK_END.length(),
        List.of(new Replacement("", automatic)));
  }

  private boolean isAfterLinkOrCategory(final int index) {
    return Stream.<List<? extends Element>>of(analysis.getInternalLinks(), analysis.getCategories())
        .flatMap(List::stream)
        .anyMatch(element -> element.end() == index);
  }

  private boolean isGalleryLineEnd(final int index) {
    final int end = index + CheckAlgorithm046.LINK_END.length();
    return isAt(analysis.getText(), end, LINE_END)
        && galleries.stream().anyMatch(gallery -> gallery.begin() <= index && end <= gallery.end());
  }

  private boolean hasUnmatchedOpeningBracketsBefore(final int limit) {
    final String text = analysis.getText();
    int index = text.indexOf(CheckAlgorithm046.LINK_START);
    while (index >= 0 && index < limit) {
      if (!squareBracketBegins.contains(index) && !ignoredAreas.contains(index)) {
        return true;
      }
      index = text.indexOf(CheckAlgorithm046.LINK_START, index + 1);
    }
    return false;
  }

  private boolean isArticle() {
    return analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id;
  }

  private static boolean isAt(final String text, final int index, final char character) {
    return index >= 0 && index < text.length() && text.charAt(index) == character;
  }
}
