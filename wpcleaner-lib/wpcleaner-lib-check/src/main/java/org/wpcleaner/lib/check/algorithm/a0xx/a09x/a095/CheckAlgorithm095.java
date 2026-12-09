package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a095;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.IgnoredTemplates;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm095 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 95;
  private static final String PARAMETER_IGNORE_TEMPLATES = "ignore_templates";
  private static final String PARAMETER_IGNORE_PARAMETERS = "ignore_parameters";
  private static final Set<Integer> USER_NAMESPACES =
      Set.of(
          CommonNamespaces.USER.id,
          CommonNamespaces.USER_TALK.id,
          CommonNamespaces.DRAFT.id,
          CommonNamespaces.DRAFT_TALK.id);

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm095(final CheckWikiConfigurationRepository checkWikiRepository) {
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
    final Predicate<InternalLinkElement> ignored = createIgnoredFilter(analysis);
    return Stream.concat(
            analysis.getInternalLinks().stream()
                .filter(link -> isInUserSpace(link.title()))
                .filter(Predicate.not(ignored))
                .map(CheckAlgorithm095::createLinkError),
            analysis.getTemplates().stream()
                .filter(template -> isInUserSpace(template.title()))
                .map(template -> createError(template, List.of())))
        .sorted(Comparator.comparingInt(CheckError::begin))
        .toList();
  }

  private Predicate<InternalLinkElement> createIgnoredFilter(final PageAnalysis analysis) {
    return IgnoredTemplates.createIgnoredFilter(
        analysis,
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()))
            .getTemplateParameters(PARAMETER_IGNORE_TEMPLATES, PARAMETER_IGNORE_PARAMETERS));
  }

  private static boolean isInUserSpace(@Nullable final PageTitle title) {
    return title != null && USER_NAMESPACES.contains(title.namespace());
  }

  private static CheckError createLinkError(final InternalLinkElement link) {
    return createError(link, List.of(new Replacement(link.displayedText(), false)));
  }

  private static CheckError createError(
      final Element element, final List<Replacement> replacements) {
    return new CheckError(ALGORITHM_NUMBER, element.begin(), element.end(), replacements);
  }
}
