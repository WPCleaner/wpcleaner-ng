package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.tag.PairedTags;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm541 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 541;
  private static final Set<TagType> OBSOLETE_TAGS =
      Set.of(HtmlTagType.CENTER, HtmlTagType.FONT, HtmlTagType.STRIKE, HtmlTagType.TT);

  private final CheckWikiConfigurationRepository checkWikiConfigurationRepository;

  public CheckAlgorithm541(
      final CheckWikiConfigurationRepository checkWikiConfigurationRepository) {
    this.checkWikiConfigurationRepository = checkWikiConfigurationRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final ObsoleteTagErrors obsoleteTagErrors =
        new ObsoleteTagErrors(
            analysis,
            ReplacementTemplates.of(
                checkWikiConfigurationRepository.getAlgorithmConfiguration(
                    analysis.getWiki(), ALGORITHM_NUMBER)));
    final List<CompleteTagElement> completeTags =
        analysis.getCompleteTags().stream().filter(tag -> isObsolete(tag.startTag())).toList();
    final PairedTags pairedTags = PairedTags.of(completeTags);
    return Stream.concat(
            completeTags.stream().map(obsoleteTagErrors::of),
            analysis.getTags().stream()
                .filter(CheckAlgorithm541::isObsolete)
                .filter(tag -> !pairedTags.contains(tag))
                .map(CheckAlgorithm541::unpairedTagError))
        .sorted(Element.COMPARATOR)
        .toList();
  }

  private static boolean isObsolete(final TagElement tag) {
    return tag.type().filter(OBSOLETE_TAGS::contains).isPresent();
  }

  private static CheckError unpairedTagError(final TagElement tag) {
    return new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of());
  }
}
