package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a063;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm063 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 63;
  private static final Set<TagType> SMALL_SURROUNDINGS =
      Set.of(WikiTagType.REF, HtmlTagType.SUB, HtmlTagType.SUP);
  private static final Set<TagType> REFERENCE_SURROUNDINGS =
      Set.of(HtmlTagType.SMALL, HtmlTagType.SUB, HtmlTagType.SUP);
  private static final Set<TagType> SUB_SUP_SURROUNDINGS =
      Set.of(HtmlTagType.SMALL, WikiTagType.REF);

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    final List<CompleteTagElement> completeTags = analysis.getCompleteTags();
    final Set<TagElement> matchedTags =
        completeTags.stream()
            .flatMap(completeTag -> Stream.of(completeTag.startTag(), completeTag.endTag()))
            .collect(Collectors.toSet());
    return Stream.of(
            analyzeSmallTags(analysis, completeTags, matchedTags),
            analyzeReferences(analysis, completeTags),
            analyzeSubSupTags(completeTags))
        .flatMap(errors -> errors)
        .distinct()
        .sorted(Element.COMPARATOR)
        .toList();
  }

  private static Stream<CheckError> analyzeSmallTags(
      final PageAnalysis analysis,
      final List<CompleteTagElement> completeTags,
      final Set<TagElement> matchedTags) {
    final Stream<CheckError> completeSmallErrors =
        Stream.concat(
                completeTags.stream()
                    .filter(completeTag -> isOfType(completeTag, HtmlTagType.SMALL)),
                analysis.getTags().stream()
                    .filter(tag -> tag.kind() == TagKind.SELF_CLOSING)
                    .filter(tag -> isOfType(tag, HtmlTagType.SMALL)))
            .flatMap(
                small -> findSurrounding(completeTags, small.begin(), SMALL_SURROUNDINGS).stream())
            .map(surrounding -> createError(surrounding, List.of()));
    final Stream<CheckError> unmatchedSmallErrors =
        analysis.getTags().stream()
            .filter(tag -> tag.kind() != TagKind.SELF_CLOSING && !matchedTags.contains(tag))
            .filter(tag -> isOfType(tag, HtmlTagType.SMALL))
            .filter(
                tag -> findSurrounding(completeTags, tag.begin(), SMALL_SURROUNDINGS).isPresent())
            .map(tag -> createError(tag, List.of()));
    return Stream.concat(completeSmallErrors, unmatchedSmallErrors);
  }

  private static Stream<CheckError> analyzeReferences(
      final PageAnalysis analysis, final List<CompleteTagElement> completeTags) {
    return Stream.concat(
            completeTags.stream().filter(completeTag -> isOfType(completeTag, WikiTagType.REF)),
            analysis.getTags().stream()
                .filter(tag -> tag.kind() == TagKind.SELF_CLOSING)
                .filter(tag -> isOfType(tag, WikiTagType.REF)))
        .flatMap(reference -> analyzeReference(analysis, completeTags, reference).stream());
  }

  private static Stream<CheckError> analyzeSubSupTags(final List<CompleteTagElement> completeTags) {
    return completeTags.stream()
        .filter(
            completeTag ->
                isOfType(completeTag, HtmlTagType.SUB) || isOfType(completeTag, HtmlTagType.SUP))
        .flatMap(
            subSup -> findSurrounding(completeTags, subSup.begin(), SUB_SUP_SURROUNDINGS).stream())
        .filter(surrounding -> isOfType(surrounding, HtmlTagType.SMALL))
        .map(surrounding -> createError(surrounding, List.of()));
  }

  private static Optional<CheckError> analyzeReference(
      final PageAnalysis analysis,
      final List<CompleteTagElement> completeTags,
      final Element reference) {
    return findSurrounding(completeTags, reference.begin(), REFERENCE_SURROUNDINGS)
        .filter(surrounding -> surrounding.startTag().end() == reference.begin())
        .filter(surrounding -> surrounding.endTag().begin() <= reference.end())
        .map(
            surrounding ->
                createError(
                    surrounding,
                    surrounding.endTag().begin() == reference.end()
                        ? List.of(createRemoval(analysis, surrounding, reference))
                        : List.of()));
  }

  private static Replacement createRemoval(
      final PageAnalysis analysis, final CompleteTagElement surrounding, final Element reference) {
    return new Replacement(
        analysis.getText().substring(reference.begin(), reference.end()),
        GT._T("Remove %s tags", TagBuilder.from(surrounding.startTag().normalizedName()).build()),
        true);
  }

  private static Optional<CompleteTagElement> findSurrounding(
      final List<CompleteTagElement> completeTags, final int index, final Set<TagType> types) {
    return completeTags.stream()
        .filter(completeTag -> completeTag.startTag().end() <= index)
        .filter(completeTag -> index < completeTag.endTag().begin())
        .filter(completeTag -> completeTag.startTag().type().filter(types::contains).isPresent())
        .max(Comparator.comparingInt(CompleteTagElement::begin));
  }

  private static boolean isOfType(final CompleteTagElement completeTag, final TagType type) {
    return isOfType(completeTag.startTag(), type);
  }

  private static boolean isOfType(final TagElement tag, final TagType type) {
    return tag.type().filter(type::equals).isPresent();
  }

  private static CheckError createError(
      final Element element, final List<Replacement> replacements) {
    return new CheckError(ALGORITHM_NUMBER, element.begin(), element.end(), replacements);
  }
}
