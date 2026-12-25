package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a542;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.ReferenceGrouper;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm542 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 542;
  private static final String PARAMETER_SEPARATOR = "separator";
  private static final String NO_PUNCTUATION = "";
  private static final char NEW_LINE = '\n';

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm542(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final Set<Element> emptyReferences = findEmptyReferences(analysis);
    if (emptyReferences.isEmpty()) {
      return List.of();
    }
    final String separator =
        checkWikiRepository
            .getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER)
            .getString(PARAMETER_SEPARATOR)
            .orElse("");
    final Context context = new Context(analysis.getText(), emptyReferences);
    return new ReferenceGrouper(NO_PUNCTUATION, separator, true, Set.of())
        .group(analysis, ReferenceGrouper.findReferences(analysis, Set.of())).stream()
            .flatMap(group -> analyzeGroup(context, group).stream())
            .toList();
  }

  private static Set<Element> findEmptyReferences(final PageAnalysis analysis) {
    return analysis.getClosedTags(WikiTagType.REF).stream()
        .filter(reference -> isEmpty(analysis.getText(), reference))
        .map(ClosedTagElement::element)
        .collect(Collectors.toUnmodifiableSet());
  }

  private static boolean isEmpty(final String text, final ClosedTagElement reference) {
    if (!reference.startTag().attributes().isEmpty()) {
      return false;
    }
    if (reference.startTag().kind() == TagKind.SELF_CLOSING) {
      return true;
    }
    final int contentEnd = text.lastIndexOf('<', reference.end() - 1);
    return text.substring(reference.startTag().end(), contentEnd).isBlank();
  }

  private static List<CheckError> analyzeGroup(final Context context, final List<Element> group) {
    final List<CheckError> errors = new ArrayList<>();
    int first = 0;
    while (first < group.size()) {
      int after = first;
      while (after < group.size() && context.emptyReferences().contains(group.get(after))) {
        after++;
      }
      if (after > first) {
        errors.add(createError(context, group, first, after));
      }
      first = after + 1;
    }
    return errors;
  }

  private static CheckError createError(
      final Context context, final List<Element> group, final int first, final int after) {
    int begin = group.get(first).begin();
    int end = group.get(after - 1).end();
    if (first > 0) {
      final int previousEnd = group.get(first - 1).end();
      if (context.spansAtMostOneLineBreak(previousEnd, begin)) {
        begin = previousEnd;
      }
    } else if (after < group.size()) {
      final int nextBegin = group.get(after).begin();
      if (context.spansAtMostOneLineBreak(end, nextBegin)) {
        end = nextBegin;
      }
    }
    return new CheckError(ALGORITHM_NUMBER, begin, end, List.of(new Replacement("", false)));
  }

  private record Context(String text, Set<Element> emptyReferences) {

    private boolean spansAtMostOneLineBreak(final int from, final int to) {
      final String between = text.substring(from, to);
      return between.indexOf(NEW_LINE) == between.lastIndexOf(NEW_LINE);
    }
  }
}
