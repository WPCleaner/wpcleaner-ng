package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a059;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm059 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 59;
  private static final String PARAMETER_TEMPLATES = "templates";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm059(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(GlobalFix.firstReplacements(GT._T("Delete all"), this::analyze));
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final Map<Integer, TagElement> breaks =
        analysis.getTags().stream()
            .filter(tag -> tag.type().filter(HtmlTagType.BR::equals).isPresent())
            .collect(Collectors.toMap(TagElement::end, tag -> tag));
    if (breaks.isEmpty()) {
      return List.of();
    }
    final Set<PageTitle> ignoredTemplates = findIgnoredTemplates(analysis);
    final TrailingBreaks trailingBreaks =
        new TrailingBreaks(
            analysis.getText(),
            breaks,
            analysis.getComments().stream()
                .collect(Collectors.toMap(CommentElement::end, comment -> comment)),
            analysis.getCompleteTags().stream()
                .filter(
                    tag ->
                        WikiTagType.HIERO
                            .getNormalizedName()
                            .equals(tag.startTag().normalizedName()))
                .collect(Collectors.toMap(CompleteTagElement::end, tag -> tag)));
    return analysis.getTemplates().stream()
        .filter(template -> !ignoredTemplates.contains(template.title()))
        .map(TemplateElement::parameters)
        .flatMap(List::stream)
        .map(trailingBreaks::find)
        .flatMap(Optional::stream)
        .toList();
  }

  private Set<PageTitle> findIgnoredTemplates(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    return configuration.getStrings(PARAMETER_TEMPLATES).stream()
        .flatMap(name -> analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id).stream())
        .collect(Collectors.toSet());
  }

  private record TrailingBreaks(
      String text,
      Map<Integer, TagElement> breaks,
      Map<Integer, CommentElement> comments,
      Map<Integer, CompleteTagElement> hieroglyphs) {

    private Optional<CheckError> find(final TemplateParameter parameter) {
      final List<Element> trailingElements = findTrailingElements(parameter);
      final List<TagElement> lineBreaks =
          trailingElements.stream()
              .filter(TagElement.class::isInstance)
              .map(TagElement.class::cast)
              .toList();
      if (lineBreaks.isEmpty()) {
        return Optional.empty();
      }
      final Optional<CompleteTagElement> hieroglyph =
          trailingElements.stream()
              .filter(CompleteTagElement.class::isInstance)
              .map(CompleteTagElement.class::cast)
              .reduce((first, second) -> second);
      final int errorBegin = lineBreaks.getLast().begin();
      final int errorEnd =
          hieroglyph.map(CompleteTagElement::begin).orElseGet(lineBreaks.getFirst()::end);
      final boolean automatic =
          lineBreaks.stream().allMatch(lineBreak -> lineBreak.attributes().isEmpty());
      return Optional.of(
          new CheckError(
              ALGORITHM_NUMBER,
              errorBegin,
              errorEnd,
              hieroglyph.isPresent()
                  ? List.of()
                  : List.of(new Replacement(keptComments(errorBegin, errorEnd), automatic))));
    }

    private List<Element> findTrailingElements(final TemplateParameter parameter) {
      final int valueBegin = parameter.end() - parameter.value().length();
      final List<Element> elements = new ArrayList<>();
      Optional<Element> previous =
          findElementEndingAt(skipWhitespace(valueBegin, parameter.end()), valueBegin, true);
      while (previous.isPresent()) {
        elements.add(previous.get());
        previous =
            findElementEndingAt(
                skipWhitespace(valueBegin, previous.get().begin()),
                valueBegin,
                elements.stream().noneMatch(TagElement.class::isInstance));
      }
      return elements;
    }

    private Optional<Element> findElementEndingAt(
        final int index, final int valueBegin, final boolean hieroglyphAllowed) {
      final Stream<Optional<? extends Element>> candidates =
          Stream.of(
              Optional.ofNullable(breaks.get(index)),
              Optional.ofNullable(comments.get(index)),
              Optional.ofNullable(hieroglyphs.get(index)).filter(tag -> hieroglyphAllowed));
      return candidates
          .<Element>flatMap(Optional::stream)
          .filter(element -> element.begin() >= valueBegin)
          .findFirst();
    }

    private String keptComments(final int begin, final int end) {
      return comments.values().stream()
          .filter(comment -> comment.begin() >= begin && comment.end() <= end)
          .sorted(Comparator.comparingInt(CommentElement::begin))
          .map(comment -> text.substring(comment.begin(), comment.end()))
          .collect(Collectors.joining());
    }

    private int skipWhitespace(final int begin, final int end) {
      int index = end;
      while (index > begin && Character.isWhitespace(text.charAt(index - 1))) {
        index--;
      }
      return index;
    }
  }
}
