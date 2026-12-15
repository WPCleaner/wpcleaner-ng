package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a514;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.reference.Reference;
import org.wpcleaner.lib.check.algorithm.reference.ReferenceCollector;
import org.wpcleaner.lib.check.algorithm.reference.ReferencesTemplateDefinitions;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateGroups;

@Component
public class CheckAlgorithm514 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 514;
  private static final String PARAMETER_REF_BY_TEMPLATE = "ref_by_template";
  private static final int MAX_REPLACEMENTS = 40;
  private static final String MORE_REPLACEMENTS = "...";
  private static final Comparator<ReferenceName> NAME_ORDER =
      Comparator.comparing(ReferenceName::group).thenComparing(ReferenceName::name);

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm514(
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
    final WPCleanerConfiguration wpcleanerConfiguration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final List<Reference> namedReferences =
        new ReferenceCollector(
                analysis,
                ReferencesTemplateDefinitions.of(
                    analysis,
                    wpcleanerConfiguration.getLines(WPCleanerParameter.REFERENCES_TEMPLATES)))
            .findReferences().stream().filter(reference -> reference.name() != null).toList();
    final List<Reference> usages =
        namedReferences.stream().filter(reference -> !reference.hasContent()).toList();
    if (usages.isEmpty()) {
      return List.of();
    }
    final Set<ReferenceName> definedNames =
        namedReferences.stream()
            .filter(Reference::hasContent)
            .map(ReferenceName::of)
            .collect(Collectors.toSet());
    final Set<String> namesDefinedByTemplates =
        findNamesDefinedByTemplates(analysis, wpcleanerConfiguration);
    final List<Suggestion> suggestions = createSuggestions(definedNames);
    return usages.stream()
        .filter(
            usage ->
                !definedNames.contains(ReferenceName.of(usage))
                    && !isDefinedByTemplate(usage, namesDefinedByTemplates))
        .map(usage -> new CheckError(ALGORITHM_NUMBER, usage.begin(), usage.end(), suggestions))
        .toList();
  }

  private static boolean isDefinedByTemplate(
      final Reference usage, final Set<String> namesDefinedByTemplates) {
    return usage.group().isEmpty() && namesDefinedByTemplates.contains(usage.name());
  }

  private Set<String> findNamesDefinedByTemplates(
      final PageAnalysis analysis, final WPCleanerConfiguration wpcleanerConfiguration) {
    final Map<String, List<String>> namesByTemplate =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()))
            .getTemplateParameterLists(
                PARAMETER_REF_BY_TEMPLATE,
                TemplateGroups.of(
                    wpcleanerConfiguration.getLines(WPCleanerParameter.TEMPLATE_GROUPS)));
    if (namesByTemplate.isEmpty()) {
      return Set.of();
    }
    final Set<PageTitle> usedTemplates =
        analysis.getTemplates().stream().map(TemplateElement::title).collect(Collectors.toSet());
    return namesByTemplate.entrySet().stream()
        .filter(
            entry ->
                analysis
                    .normalizeTitle(entry.getKey(), CommonNamespaces.TEMPLATE.id)
                    .filter(usedTemplates::contains)
                    .isPresent())
        .flatMap(entry -> entry.getValue().stream())
        .collect(Collectors.toSet());
  }

  private static List<Suggestion> createSuggestions(final Set<ReferenceName> definedNames) {
    final Stream<Suggestion> replacements =
        definedNames.stream()
            .sorted(NAME_ORDER)
            .limit(MAX_REPLACEMENTS)
            .map(name -> new Replacement(Reference.closedTag(name.group(), name.name()), false));
    return definedNames.size() > MAX_REPLACEMENTS
        ? Stream.concat(replacements, Stream.of(new Information(MORE_REPLACEMENTS))).toList()
        : replacements.toList();
  }
}
