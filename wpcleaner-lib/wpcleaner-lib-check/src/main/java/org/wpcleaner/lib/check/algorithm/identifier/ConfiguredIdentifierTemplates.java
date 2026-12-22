package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Component
public class ConfiguredIdentifierTemplates {

  private static final Map<WPCleanerParameter, List<String>> DEFAULT_TEMPLATES =
      Map.of(
          WPCleanerParameter.ISBN_TEMPLATES, List.of("ISBN|1"),
          WPCleanerParameter.ISSN_TEMPLATES, List.of("ISSN|1"));

  private final WikiCacheRepository wikiCacheRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final NamespaceRepository namespaceRepository;
  private final Map<WPCleanerParameter, WikiCacheKey<List<IdentifierTemplate>>> templatesCacheKeys =
      new ConcurrentHashMap<>();
  private final Map<WPCleanerParameter, WikiCacheKey<List<IdentifierTemplate>>>
      helpNeededTemplatesCacheKeys = new ConcurrentHashMap<>();
  private final Map<WPCleanerParameter, WikiCacheKey<List<IgnoredIdentifierTemplate>>>
      ignoredTemplatesCacheKeys = new ConcurrentHashMap<>();
  private final Map<WPCleanerParameter, WikiCacheKey<List<IgnoredIdentifierTemplate>>>
      ignoredIncorrectTemplatesCacheKeys = new ConcurrentHashMap<>();

  public ConfiguredIdentifierTemplates(
      final WikiCacheRepository wikiCacheRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final NamespaceRepository namespaceRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.namespaceRepository = namespaceRepository;
  }

  public List<IdentifierTemplate> templates(
      final WikiDefinition wiki, final WPCleanerParameter parameter) {
    return getCached(templatesCacheKeys, wiki, parameter, IdentifierTemplate::of);
  }

  public List<IdentifierTemplate> helpNeededTemplates(
      final WikiDefinition wiki, final WPCleanerParameter parameter) {
    return getCached(
        helpNeededTemplatesCacheKeys, wiki, parameter, IdentifierTemplate::ofHelpNeeded);
  }

  public List<IgnoredIdentifierTemplate> ignoredTemplates(
      final WikiDefinition wiki, final WPCleanerParameter parameter) {
    return getCached(ignoredTemplatesCacheKeys, wiki, parameter, IgnoredIdentifierTemplate::of);
  }

  public List<IgnoredIdentifierTemplate> ignoredIncorrectTemplates(
      final WikiDefinition wiki, final WPCleanerParameter parameter) {
    return getCached(
        ignoredIncorrectTemplatesCacheKeys,
        wiki,
        parameter,
        IgnoredIdentifierTemplate::ofIncorrect);
  }

  public List<IgnoredIdentifierTemplate> magicLinksIgnoredParameters(final WikiDefinition wiki) {
    return ignoredIncorrectTemplates(wiki, WPCleanerParameter.MAGIC_LINKS_IGNORE_PARAMETERS);
  }

  private <T> T getCached(
      final Map<WPCleanerParameter, WikiCacheKey<T>> cacheKeys,
      final WikiDefinition wiki,
      final WPCleanerParameter parameter,
      final BiFunction<List<String>, PageTitleNormalizer, T> parser) {
    return wikiCacheRepository.getCached(
        wiki,
        cacheKeys.computeIfAbsent(
            parameter,
            key ->
                new WikiCacheKey<>(
                    cachedWiki ->
                        parser.apply(
                            lines(cachedWiki, key),
                            namespaceRepository.getTitleNormalizer(cachedWiki)))));
  }

  private List<String> lines(final WikiDefinition wiki, final WPCleanerParameter parameter) {
    final WPCleanerConfiguration configuration = wpcleanerRepository.getConfiguration(wiki);
    final List<String> defaultLines = DEFAULT_TEMPLATES.get(parameter);
    return defaultLines != null && configuration.getString(parameter).isEmpty()
        ? defaultLines
        : configuration.getLines(parameter);
  }
}
