package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a527;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.reference.ReferenceCollector;
import org.wpcleaner.lib.check.algorithm.reference.ReferenceName;
import org.wpcleaner.lib.check.algorithm.reference.ReferencesTemplateDefinitions;

@Component
public class CheckAlgorithm527 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 527;

  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm527(final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (!ReferenceCollector.hasSeveralCompleteRefs(analysis)) {
      return List.of();
    }
    final ReferencesTemplateDefinitions referencesTemplates =
        ReferencesTemplateDefinitions.of(
            analysis,
            wpcleanerRepository
                .getConfiguration(analysis.getWiki())
                .getLines(WPCleanerParameter.REFERENCES_TEMPLATES));
    final Map<ReferenceName, List<DefinedReference>> referencesByName =
        new ReferenceCollector(analysis, referencesTemplates)
            .findReferences().stream()
                .flatMap(reference -> DefinedReference.of(analysis, reference).stream())
                .collect(
                    Collectors.groupingBy(
                        DefinedReference::name, LinkedHashMap::new, Collectors.toList()));
    return referencesByName.values().stream()
        .filter(references -> references.size() > 1)
        .flatMap(references -> new ContentDifferences(references).createErrors().stream())
        .sorted(Element.COMPARATOR)
        .toList();
  }
}
