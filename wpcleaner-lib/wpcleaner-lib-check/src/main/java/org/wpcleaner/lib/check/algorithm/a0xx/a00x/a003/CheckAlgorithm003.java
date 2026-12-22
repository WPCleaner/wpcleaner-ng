package org.wpcleaner.lib.check.algorithm.a0xx.a00x.a003;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.ReferenceGrouper;
import org.wpcleaner.lib.check.algorithm.ReferencesTemplates;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm003 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 3;
  private static final String PARAMETER_BEFORE_TEMPLATES = "before_templates";
  private static final String PARAMETER_BEFORE_TITLES = "before_titles";
  private static final String PARAMETER_INSERT = "insert";
  private static final String PARAMETER_REF_TEMPLATES = "ref_templates";
  private static final String PARAMETER_REFERENCES_TEMPLATES = "references_templates";
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String PARAMETER_TITLES = "titles";
  private static final String REFERENCES_TAG = "<references />";
  private static final String INCORRECT_END_TAG = "</references/>";
  private static final String END_TAG = "</references>";
  private static final char TAG_START = '<';

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<ReferencesTemplates> cachedReferencesTemplates =
      new WikiCacheKey<>(this::createReferencesTemplates);

  public CheckAlgorithm003(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER);
    final List<Element> references =
        ReferenceGrouper.findReferences(
            analysis,
            analysis.normalizeTemplateTitles(configuration.getStrings(PARAMETER_REF_TEMPLATES)));
    if (references.isEmpty()
        || hasReferencesTag(analysis)
        || wikiCacheRepository
            .getCached(analysis.getWiki(), cachedReferencesTemplates)
            .isUsedIn(analysis)) {
      return List.of();
    }
    final Element lastReference = references.getLast();
    final List<CheckError> errors = new ArrayList<>();
    errors.add(
        new CheckError(ALGORITHM_NUMBER, lastReference.begin(), lastReference.end(), List.of()));
    final List<TagElement> referencesTags = findReferencesTags(analysis);
    if (referencesTags.isEmpty()) {
      configuration
          .getString(PARAMETER_INSERT)
          .map(String::trim)
          .filter(insert -> !insert.isEmpty())
          .ifPresent(
              insert ->
                  errors.addAll(
                      new ReferencesInsertion(
                              ALGORITHM_NUMBER,
                              insert,
                              configuration.getStrings(PARAMETER_TITLES),
                              configuration.getStrings(PARAMETER_BEFORE_TITLES),
                              analysis.normalizeTemplateTitles(
                                  configuration.getStrings(PARAMETER_BEFORE_TEMPLATES)))
                          .suggest(analysis, lastReference)));
      return List.copyOf(errors);
    }
    referencesTags.forEach(
        tag ->
            errors.add(
                new CheckError(
                    ALGORITHM_NUMBER,
                    tag.begin(),
                    tag.end(),
                    referencesTags.size() == 1
                        ? List.of(new Replacement(REFERENCES_TAG, GT._T("Close tag"), false))
                        : List.of())));
    if (referencesTags.size() == 1) {
      findIncorrectEndTag(analysis, referencesTags.getFirst(), references).ifPresent(errors::add);
    }
    return List.copyOf(errors);
  }

  private static Optional<CheckError> findIncorrectEndTag(
      final PageAnalysis analysis, final TagElement referencesTag, final List<Element> references) {
    final String text = analysis.getText();
    int index = referencesTag.end();
    while (index < text.length()) {
      if (Character.isWhitespace(text.charAt(index))) {
        index++;
      } else if (text.charAt(index) == TAG_START) {
        final int currentIndex = index;
        final Optional<Element> reference =
            references.stream().filter(element -> element.begin() == currentIndex).findFirst();
        if (reference.isEmpty()) {
          return text.startsWith(INCORRECT_END_TAG, index)
              ? Optional.of(
                  new CheckError(
                      ALGORITHM_NUMBER,
                      index,
                      index + INCORRECT_END_TAG.length(),
                      List.of(new Replacement(END_TAG, true))))
              : Optional.empty();
        }
        index = reference.get().end();
      } else {
        return Optional.empty();
      }
    }
    return Optional.empty();
  }

  private static boolean hasReferencesTag(final PageAnalysis analysis) {
    return !analysis.getClosedTags(WikiTagType.REFERENCES).isEmpty();
  }

  private static List<TagElement> findReferencesTags(final PageAnalysis analysis) {
    return analysis.getTags().stream()
        .filter(tag -> tag.is(WikiTagType.REFERENCES))
        .filter(tag -> !analysis.getText().startsWith(INCORRECT_END_TAG, tag.begin()))
        .toList();
  }

  private ReferencesTemplates createReferencesTemplates(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER);
    final List<String> templates = configuration.getUnsplitStrings(PARAMETER_TEMPLATES);
    return ReferencesTemplates.of(
        templates.isEmpty()
            ? configuration.getUnsplitStrings(PARAMETER_REFERENCES_TEMPLATES)
            : templates,
        namespaceRepository.getTitleNormalizer(wiki));
  }
}
