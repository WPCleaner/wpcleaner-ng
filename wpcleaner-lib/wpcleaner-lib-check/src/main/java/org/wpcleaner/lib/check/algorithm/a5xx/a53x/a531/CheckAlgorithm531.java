package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a531;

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
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateGroups;

@Component
public class CheckAlgorithm531 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 531;
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String PARAMETER_GROUPS = "groups";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm531(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<ClosedTagElement> references = ReferenceTags.findClosed(analysis);
    if (references.isEmpty()) {
      return List.of();
    }
    final List<CheckError> errors = new ArrayList<>(findNestedReferences(references));
    errors.addAll(findProhibitedTemplates(analysis, references));
    errors.sort(Element.COMPARATOR);
    return errors;
  }

  private static List<CheckError> findNestedReferences(final List<ClosedTagElement> references) {
    final List<CheckError> errors = new ArrayList<>();
    int lastEnd = 0;
    for (final ClosedTagElement reference : references) {
      if (reference.begin() < lastEnd) {
        errors.add(createError(reference));
      }
      lastEnd = Math.max(lastEnd, reference.end());
    }
    return errors;
  }

  private List<CheckError> findProhibitedTemplates(
      final PageAnalysis analysis, final List<ClosedTagElement> references) {
    final Set<PageTitle> prohibitedTemplates = findProhibitedTemplates(analysis);
    if (prohibitedTemplates.isEmpty()) {
      return List.of();
    }
    return analysis.getTemplates().stream()
        .filter(template -> prohibitedTemplates.contains(template.title()))
        .filter(template -> isInsideOne(template, references))
        .map(CheckAlgorithm531::createError)
        .toList();
  }

  private static boolean isInsideOne(
      final TemplateElement template, final List<ClosedTagElement> references) {
    return references.stream()
        .anyMatch(
            reference -> reference.begin() < template.begin() && template.end() <= reference.end());
  }

  private Set<PageTitle> findProhibitedTemplates(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER);
    final TemplateGroups groups =
        TemplateGroups.of(
            wpcleanerRepository
                .getConfiguration(analysis.getWiki())
                .getLines(WPCleanerParameter.TEMPLATE_GROUPS));
    return configuration.getTemplateNames(PARAMETER_TEMPLATES, PARAMETER_GROUPS, groups).stream()
        .flatMap(name -> analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id).stream())
        .collect(Collectors.toSet());
  }

  private static CheckError createError(final Element element) {
    return new CheckError(ALGORITHM_NUMBER, element.begin(), element.end(), List.of());
  }
}
