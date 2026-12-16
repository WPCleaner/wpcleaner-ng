package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a518;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm518 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 518;
  private static final char LESS_THAN = '<';
  private static final char GREATER_THAN = '>';
  private static final char SPACE = ' ';
  private static final char LINE_BREAK = '\n';
  private static final String LESS_THAN_ENTITY = "&lt;";
  private static final String GREATER_THAN_ENTITY = "&gt;";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm518(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() != CommonNamespaces.MAIN.id) {
      return List.of();
    }
    final Map<TagElement, CompleteTagElement> completeTagsByStart =
        analysis.getCompleteTags(WikiTagType.NOWIKI).stream()
            .collect(Collectors.toMap(CompleteTagElement::startTag, Function.identity()));
    final List<TagElement> completeEnds =
        completeTagsByStart.values().stream().map(CompleteTagElement::endTag).toList();
    final SpecialCharacterTemplates templates = readTemplates(analysis);
    final List<CheckError> errors = new ArrayList<>();
    for (final TagElement tag : analysis.getTags()) {
      if (!tag.is(WikiTagType.NOWIKI) || completeEnds.contains(tag)) {
        continue;
      }
      final CompleteTagElement completeTag = completeTagsByStart.get(tag);
      if (completeTag != null) {
        errors.add(createCompleteTagError(analysis, completeTag, templates));
      } else if (tag.kind() == TagKind.SELF_CLOSING) {
        errors.add(createSelfClosingTagError(analysis, tag));
      } else {
        errors.add(createPartialTagError(tag));
      }
    }
    return errors;
  }

  private SpecialCharacterTemplates readTemplates(final PageAnalysis analysis) {
    return SpecialCharacterTemplates.of(
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of())));
  }

  private static CheckError createPartialTagError(final TagElement tag) {
    return new CheckError(
        ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of(new Replacement("", false)));
  }

  private static CheckError createSelfClosingTagError(
      final PageAnalysis analysis, final TagElement tag) {
    return findLinkWithOnlyThisTag(analysis, tag)
        .map(
            link ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    link.begin(),
                    link.end(),
                    List.of(new Replacement("", false))))
        .orElseGet(
            () ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    tag.begin(),
                    tag.end(),
                    List.of(
                        new Replacement(String.valueOf(SPACE), false),
                        new Replacement("", false))));
  }

  private static Optional<InternalLinkElement> findLinkWithOnlyThisTag(
      final PageAnalysis analysis, final TagElement tag) {
    final String tagText = analysis.getText().substring(tag.begin(), tag.end());
    return analysis.getInternalLinks().stream()
        .filter(tag::isInside)
        .filter(link -> link.text() != null && link.text().strip().equals(tagText))
        .findFirst();
  }

  private static CheckError createCompleteTagError(
      final PageAnalysis analysis,
      final CompleteTagElement tag,
      final SpecialCharacterTemplates templates) {
    final String content = analysis.getText().substring(tag.startTag().end(), tag.endTag().begin());
    final List<Replacement> replacements = new ArrayList<>();
    final String withTemplates = templates.replaceCharacters(content);
    if (!withTemplates.equals(content)) {
      replacements.add(new Replacement(withTemplates, false));
    }
    escapeSingleTag(content)
        .ifPresent(escaped -> replacements.add(new Replacement(escaped, false)));
    replacements.add(
        new Replacement(
            isAtLineStart(analysis.getText(), tag.begin()) ? removeLeadingSpaces(content) : content,
            false));
    return new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), replacements);
  }

  private static Optional<String> escapeSingleTag(final String content) {
    if (content.length() < 2
        || content.charAt(0) != LESS_THAN
        || content.charAt(content.length() - 1) != GREATER_THAN) {
      return Optional.empty();
    }
    final String inner = content.substring(1, content.length() - 1);
    if (inner.indexOf(LESS_THAN) >= 0 || inner.indexOf(GREATER_THAN) >= 0) {
      return Optional.empty();
    }
    return Optional.of(LESS_THAN_ENTITY + inner + GREATER_THAN_ENTITY);
  }

  private static String removeLeadingSpaces(final String content) {
    int index = 0;
    while (index < content.length() && content.charAt(index) == SPACE) {
      index++;
    }
    return content.substring(index);
  }

  private static boolean isAtLineStart(final String text, final int index) {
    return index > 0 && text.charAt(index - 1) == LINE_BREAK;
  }
}
