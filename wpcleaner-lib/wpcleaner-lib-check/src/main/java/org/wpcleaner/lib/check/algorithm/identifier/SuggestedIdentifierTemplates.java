package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Component
public class SuggestedIdentifierTemplates {

  private static final int FIELD_SUGGESTED = 2;
  private static final String PARAMETER_SEPARATOR = ",";

  private final WikiCacheRepository wikiCacheRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final Map<WPCleanerParameter, WikiCacheKey<List<SuggestedIdentifierTemplate>>>
      suggestedTemplates = new ConcurrentHashMap<>();

  public SuggestedIdentifierTemplates(
      final WikiCacheRepository wikiCacheRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wikiCacheRepository = wikiCacheRepository;
    this.wpcleanerRepository = wpcleanerRepository;
  }

  public List<SuggestedIdentifierTemplate> of(
      final WikiDefinition wiki, final WPCleanerParameter templates) {
    return wikiCacheRepository.getCached(
        wiki, suggestedTemplates.computeIfAbsent(templates, this::createCacheKey));
  }

  private WikiCacheKey<List<SuggestedIdentifierTemplate>> createCacheKey(
      final WPCleanerParameter templates) {
    return new WikiCacheKey<>(wiki -> parse(wiki, templates));
  }

  private List<SuggestedIdentifierTemplate> parse(
      final WikiDefinition wiki, final WPCleanerParameter templates) {
    return wpcleanerRepository.getConfiguration(wiki).getLines(templates).stream()
        .map(ConfigurationParser::splitLine)
        .filter(fields -> fields.size() > FIELD_SUGGESTED)
        .filter(fields -> Boolean.parseBoolean(fields.get(FIELD_SUGGESTED)))
        .map(
            fields ->
                new SuggestedIdentifierTemplate(
                    fields.getFirst(), fields.get(1).split(PARAMETER_SEPARATOR, -1)[0]))
        .toList();
  }
}
