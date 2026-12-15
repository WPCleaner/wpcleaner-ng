package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a081;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentedText;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TextInput;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.reference.Reference;

final class UnnamedReferenceSuggestions {

  private static final String UNAUTHORIZED_CHARACTERS = "[]\"<>";
  private static final String DIGITS = "0123456789";
  private static final String NAME_START = " name=\"";
  private static final String NAME_END = "\"";

  private final PageAnalysis analysis;
  private final Map<PageTitle, List<String>> titleParameters;
  private final String namePrefix;
  private final boolean automatic;
  private final Set<String> usedNames;

  UnnamedReferenceSuggestions(
      final PageAnalysis analysis,
      final List<Reference> references,
      final Map<String, List<String>> templateParameters,
      final String namePrefix,
      final boolean automatic) {
    this.analysis = analysis;
    this.titleParameters = normalize(analysis, templateParameters);
    this.namePrefix = namePrefix;
    this.automatic = automatic;
    this.usedNames = new HashSet<>();
    references.stream().map(Reference::name).filter(Objects::nonNull).forEach(usedNames::add);
  }

  private static Map<PageTitle, List<String>> normalize(
      final PageAnalysis analysis, final Map<String, List<String>> templateParameters) {
    final Map<PageTitle, List<String>> normalized = new HashMap<>();
    templateParameters.forEach(
        (template, parameters) ->
            analysis
                .normalizeTitle(template, CommonNamespaces.TEMPLATE.id)
                .ifPresent(
                    title ->
                        normalized.merge(title, parameters, UnnamedReferenceSuggestions::concat)));
    return Map.copyOf(normalized);
  }

  private static List<String> concat(final List<String> first, final List<String> second) {
    return Stream.concat(first.stream(), second.stream()).toList();
  }

  List<Suggestion> create(final Reference reference) {
    final String text = analysis.getText();
    final int contentBegin = reference.startTag().end();
    final List<ExternalLinkElement> links =
        analysis.getExternalLinks().stream()
            .filter(link -> link.begin() >= contentBegin && link.end() <= reference.end())
            .toList();
    final List<String> templateNames = findTemplateNames(reference);
    final List<Suggestion> suggestions = new ArrayList<>();
    createNameReplacement(reference, templateNames).ifPresent(suggestions::add);
    final String tagStart = text.substring(reference.startTag().begin(), contentBegin - 1);
    suggestions.add(
        new TextInput(
            GT._T("Give a name to the <ref> tag"),
            GT._T("What name would you like to use for the <ref> tag ?"),
            tagStart + NAME_START,
            NAME_END + text.substring(contentBegin - 1, reference.end()),
            UNAUTHORIZED_CHARACTERS,
            Stream.concat(templateNames.stream(), findLinkNames(links)).findFirst().orElse("")));
    links.forEach(
        link -> suggestions.add(new ExternalView(GT._T("External Viewer"), link.target())));
    return List.copyOf(suggestions);
  }

  private Optional<Replacement> createNameReplacement(
      final Reference reference, final List<String> templateNames) {
    if (!templateNames.isEmpty()) {
      return Optional.of(templateNames.getFirst())
          .filter(usedNames::add)
          .map(
              name ->
                  createReplacement(
                      reference, name, GT._T("Name the reference from template parameter")));
    }
    if (namePrefix.isEmpty() || DIGITS.indexOf(namePrefix.charAt(0)) >= 0) {
      return Optional.empty();
    }
    final String name =
        IntStream.iterate(1, number -> number + 1)
            .mapToObj(number -> namePrefix + number)
            .filter(usedNames::add)
            .findFirst()
            .orElseThrow();
    return Optional.of(createReplacement(reference, name, GT._T("Generate a reference name")));
  }

  private Replacement createReplacement(
      final Reference reference, final String name, final String label) {
    return new Replacement(
        Reference.openTag(reference.group(), name)
            + analysis.getText().substring(reference.startTag().end(), reference.end()),
        label,
        automatic);
  }

  private List<String> findTemplateNames(final Reference reference) {
    final CommentedText commentedText =
        new CommentedText(analysis.getText(), analysis.getComments());
    return analysis.getTemplates().stream()
        .filter(template -> template.begin() >= reference.startTag().end())
        .filter(template -> template.end() <= reference.end())
        .flatMap(template -> findTemplateValues(commentedText, template))
        .flatMap(value -> cleanName(value).stream())
        .toList();
  }

  private Stream<String> findTemplateValues(
      final CommentedText commentedText, final TemplateElement template) {
    final List<IdentifierTemplateParameter> parameters = IdentifierTemplateParameter.of(template);
    return titleParameters.getOrDefault(template.title(), List.of()).stream()
        .flatMap(
            name ->
                parameters.stream()
                    .filter(parameter -> parameter.name().equals(name))
                    .findFirst()
                    .stream())
        .map(
            parameter ->
                commentedText.withoutComments(
                    parameter.parameter().end() - parameter.parameter().value().length(),
                    parameter.parameter().end()));
  }

  private static Stream<String> findLinkNames(final List<ExternalLinkElement> links) {
    return links.stream()
        .map(ExternalLinkElement::text)
        .filter(Objects::nonNull)
        .flatMap(linkText -> cleanName(linkText).stream());
  }

  private static Optional<String> cleanName(final String value) {
    final StringBuilder name = new StringBuilder();
    value
        .trim()
        .codePoints()
        .filter(character -> UNAUTHORIZED_CHARACTERS.indexOf(character) < 0)
        .forEach(name::appendCodePoint);
    final String cleaned = name.toString().trim();
    if (cleaned.isEmpty()
        || cleaned.chars().allMatch(character -> DIGITS.indexOf(character) >= 0)) {
      return Optional.empty();
    }
    return Optional.of(cleaned);
  }
}
