package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a504;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm504 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 504;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<List<TemplateConfiguration>> cachedTemplates =
      new WikiCacheKey<>(this::createTemplates);

  public CheckAlgorithm504(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<CompleteTagElement> references = analysis.getCompleteTags(WikiTagType.REF);
    if (references.isEmpty()) {
      return List.of();
    }
    final List<TemplateConfiguration> templates =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedTemplates);
    return analysis.getTitles().stream()
        .flatMap(title -> createError(analysis.getText(), title, references, templates).stream())
        .toList();
  }

  private List<TemplateConfiguration> createTemplates(final WikiDefinition wiki) {
    return TemplateConfiguration.of(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER));
  }

  private static Optional<CheckError> createError(
      final String text,
      final TitleElement title,
      final List<CompleteTagElement> allReferences,
      final List<TemplateConfiguration> templates) {
    final List<CompleteTagElement> references =
        allReferences.stream().filter(reference -> reference.isInside(title)).toList();
    if (references.isEmpty()) {
      return Optional.empty();
    }
    final int referencesBegin = references.getFirst().begin();
    final int referencesEnd = references.getLast().end();
    final String titleWithoutReferences =
        text.substring(title.begin(), referencesBegin) + text.substring(referencesEnd, title.end());
    final String referencesText = text.substring(referencesBegin, referencesEnd);
    final Stream<Replacement> templateReplacements =
        templates.stream()
            .map(template -> template.toReplacement(titleWithoutReferences, referencesText));
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            title.begin(),
            title.end(),
            Stream.concat(
                    templateReplacements, Stream.of(new Replacement(titleWithoutReferences, false)))
                .toList()));
  }
}
