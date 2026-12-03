package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a055;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

final class NestedSmallTags {

  private static final String SMALL_START =
      TagBuilder.from(HtmlTagType.SMALL.getNormalizedName()).build();
  private static final String SMALL_END =
      TagBuilder.from(HtmlTagType.SMALL.getNormalizedName()).withKind(TagKind.END).build();

  private final PageAnalysis analysis;
  private final String text;
  private final List<TagElement> smallTags;
  private final Map<TagElement, CompleteTagElement> completeTags;
  private final SmallTagEnds smallTagEnds;
  private final List<CheckError> errors;
  private int level;
  private boolean previousUnclosed;
  @Nullable private TagElement firstTag;
  private boolean firstTagReported;

  NestedSmallTags(final PageAnalysis analysis, final List<TagElement> smallTags) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.smallTags = smallTags;
    this.completeTags =
        analysis.getCompleteTags().stream()
            .filter(completeTag -> smallTags.contains(completeTag.startTag()))
            .collect(Collectors.toMap(CompleteTagElement::startTag, completeTag -> completeTag));
    this.smallTagEnds = new SmallTagEnds(analysis, smallTags);
    this.errors = new ArrayList<>();
  }

  List<CheckError> analyze() {
    for (final TagElement tag : smallTags) {
      switch (tag.kind()) {
        case START -> analyzeStartTag(tag);
        case END -> analyzeEndTag(tag);
        case SELF_CLOSING -> analyzeSelfClosingTag(tag);
      }
      previousUnclosed = isUnclosed(tag);
    }
    return errors.stream().sorted(Element.COMPARATOR).toList();
  }

  private boolean isUnclosed(final TagElement tag) {
    return tag.kind() == TagKind.START && !completeTags.containsKey(tag);
  }

  private void analyzeStartTag(final TagElement tag) {
    level++;
    if (level == 1) {
      firstTag = tag;
      firstTagReported = false;
      return;
    }
    if (!isReported(tag)) {
      return;
    }
    final TagElement outerTag = firstTag;
    if (firstTagReported || outerTag == null) {
      reportNestedTag(tag, null);
      return;
    }
    firstTagReported = true;
    reportFirstTag(outerTag);
    reportNestedTag(tag, outerTag);
  }

  private void reportFirstTag(final TagElement outerTag) {
    final Optional<Integer> possibleEnd =
        previousUnclosed && isUnclosed(outerTag) ? smallTagEnds.find(outerTag) : Optional.empty();
    if (possibleEnd.isPresent()) {
      errors.add(createClosingError(outerTag, possibleEnd.get()));
      return;
    }
    errors.add(
        new CheckError(
            CheckAlgorithm055.ALGORITHM_NUMBER, outerTag.begin(), outerTag.end(), List.of()));
    final CompleteTagElement completeTag = completeTags.get(outerTag);
    if (completeTag != null) {
      errors.add(
          new CheckError(
              CheckAlgorithm055.ALGORITHM_NUMBER,
              completeTag.endTag().begin(),
              completeTag.endTag().end(),
              List.of()));
    }
  }

  private void reportNestedTag(final TagElement tag, @Nullable final TagElement outerTag) {
    final CompleteTagElement completeTag = completeTags.get(tag);
    if (completeTag == null) {
      final Optional<Integer> possibleEnd = smallTagEnds.find(tag);
      if (possibleEnd.isPresent()) {
        errors.add(createClosingError(tag, possibleEnd.get()));
        return;
      }
      errors.add(
          new CheckError(
              CheckAlgorithm055.ALGORITHM_NUMBER,
              tag.begin(),
              tag.end(),
              previousUnclosed ? List.of(new Replacement(SMALL_END, false)) : List.of()));
      return;
    }
    errors.add(
        new CheckError(
            CheckAlgorithm055.ALGORITHM_NUMBER,
            completeTag.begin(),
            completeTag.end(),
            isDoubled(completeTag, outerTag)
                ? List.of(
                    new Replacement(
                        text.substring(tag.end(), completeTag.endTag().begin()),
                        GT._T("Remove %s tags", SMALL_START),
                        false))
                : List.of()));
  }

  private boolean isDoubled(
      final CompleteTagElement completeTag, @Nullable final TagElement outerTag) {
    if (outerTag == null) {
      return false;
    }
    final CompleteTagElement outerCompleteTag = completeTags.get(outerTag);
    return outerCompleteTag != null
        && outerTag.end() == completeTag.begin()
        && completeTag.end() == outerCompleteTag.endTag().begin();
  }

  private CheckError createClosingError(final TagElement tag, final int end) {
    return new CheckError(
        CheckAlgorithm055.ALGORITHM_NUMBER,
        tag.begin(),
        end,
        List.of(
            new Replacement(
                text.substring(tag.begin(), end) + SMALL_END, GT._T("Close tag"), false)));
  }

  private void analyzeEndTag(final TagElement tag) {
    level--;
    if (level >= 0) {
      return;
    }
    level = 0;
    errors.add(
        new CheckError(
            CheckAlgorithm055.ALGORITHM_NUMBER,
            tag.begin(),
            tag.end(),
            List.of(new Replacement("", new StrayEndTag(analysis, tag).isRemovalAutomatic()))));
  }

  private void analyzeSelfClosingTag(final TagElement tag) {
    if (level <= 0) {
      return;
    }
    final List<Replacement> replacements = new ArrayList<>();
    if (previousUnclosed) {
      replacements.add(new Replacement(SMALL_END, false));
    }
    replacements.add(new Replacement("", false));
    errors.add(
        new CheckError(CheckAlgorithm055.ALGORITHM_NUMBER, tag.begin(), tag.end(), replacements));
  }

  private boolean isReported(final TagElement tag) {
    return analysis.getPageTitle().namespace() != CommonNamespaces.FILE.id
        || analysis.getInternalLinks().stream()
            .filter(link -> link.begin() <= tag.begin() && tag.end() <= link.end())
            .map(InternalLinkElement::title)
            .filter(Objects::nonNull)
            .map(PageTitle::namespace)
            .noneMatch(
                namespace ->
                    namespace == CommonNamespaces.USER.id
                        || namespace == CommonNamespaces.USER_TALK.id);
  }
}
