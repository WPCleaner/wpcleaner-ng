package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a545;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm545 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 545;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<DeprecatedParameters> cachedParameters =
      new WikiCacheKey<>(this::createDeprecatedParameters);

  public CheckAlgorithm545(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getTemplates().isEmpty()) {
      return List.of();
    }
    final DeprecatedParameters deprecated =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedParameters);
    final boolean mainNamespace = analysis.getPageTitle().isInMainNamespace();
    return analysis.getTemplates().stream()
        .flatMap(
            template ->
                analyzeTemplate(analysis, template, deprecated.of(template.title()), mainNamespace))
        .toList();
  }

  private DeprecatedParameters createDeprecatedParameters(final WikiDefinition wiki) {
    return DeprecatedParameterConfiguration.of(
            checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER),
            wpcleanerRepository.getConfiguration(wiki))
        .deprecatedParameters(namespaceRepository.getTitleNormalizer(wiki));
  }

  private static Stream<CheckError> analyzeTemplate(
      final PageAnalysis analysis,
      final TemplateElement template,
      final Map<String, DeprecatedParameter> deprecated,
      final boolean mainNamespace) {
    if (deprecated.isEmpty()) {
      return Stream.empty();
    }
    final List<IdentifierTemplateParameter> parameters = IdentifierTemplateParameter.of(template);
    final TemplateArguments arguments = new TemplateArguments(parameters, deprecated);
    return IntStream.range(0, parameters.size())
        .filter(index -> deprecated.containsKey(parameters.get(index).name()))
        .mapToObj(
            index -> new DeprecatedArgument(analysis, arguments, index).createError(mainNamespace));
  }
}
