package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;

record PageConfiguration(
    List<Pattern> textsAfter,
    List<TextBefore> textsBefore,
    Map<PageTitle, TemplateReplacement> templates,
    Map<PageTitle, List<TemplateTextParameter>> templateParameters,
    Set<PageTitle> linksFirst,
    Set<PageTitle> linksLast,
    Map<PageTitle, Set<String>> linksFull) {

  PageConfiguration {
    textsAfter = List.copyOf(textsAfter);
    textsBefore = List.copyOf(textsBefore);
    templates = Map.copyOf(templates);
    templateParameters = Map.copyOf(templateParameters);
    linksFirst = Set.copyOf(linksFirst);
    linksLast = Set.copyOf(linksLast);
    linksFull = Map.copyOf(linksFull);
  }

  static PageConfiguration of(
      final ErrorConfiguration configuration, final PageTitleNormalizer titleNormalizer) {
    return new PageConfiguration(
        configuration.textsAfter(),
        configuration.textsBefore(),
        byTitle(
            titleNormalizer,
            CommonNamespaces.TEMPLATE.id,
            configuration.templates().stream()
                .collect(
                    Collectors.toMap(
                        TemplateReplacement::template, Function.identity(), (first, _) -> first))),
        byTitle(titleNormalizer, CommonNamespaces.TEMPLATE.id, configuration.templateParameters()),
        titles(titleNormalizer, configuration.linksFirst()),
        titles(titleNormalizer, configuration.linksLast()),
        byTitle(titleNormalizer, CommonNamespaces.MAIN.id, configuration.linksFull()));
  }

  Optional<ConfiguredTemplate> findConfiguredTemplate(final TemplateElement template) {
    return Optional.ofNullable(templates.get(template.title()))
        .map(replacement -> new ConfiguredTemplate(template, replacement));
  }

  boolean isFull(@Nullable final PageTitle title, final String url) {
    return Optional.ofNullable(title)
        .map(linksFull::get)
        .filter(urls -> urls.isEmpty() || urls.contains(url))
        .isPresent();
  }

  private static Set<PageTitle> titles(
      final PageTitleNormalizer titleNormalizer, final Collection<String> names) {
    return names.stream()
        .flatMap(name -> titleNormalizer.normalize(name, CommonNamespaces.MAIN.id).stream())
        .collect(Collectors.toUnmodifiableSet());
  }

  private static <T> Map<PageTitle, T> byTitle(
      final PageTitleNormalizer titleNormalizer,
      final int namespace,
      final Map<String, T> valuesByName) {
    final Map<PageTitle, T> valuesByTitle = new HashMap<>();
    valuesByName.forEach(
        (name, value) ->
            titleNormalizer
                .normalize(name, namespace)
                .ifPresent(title -> valuesByTitle.putIfAbsent(title, value)));
    return valuesByTitle;
  }
}
