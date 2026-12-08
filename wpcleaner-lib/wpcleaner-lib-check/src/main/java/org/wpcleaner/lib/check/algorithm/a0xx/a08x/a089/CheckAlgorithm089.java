package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a089;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.function.FunctionElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.sortkey.SortKeyReplacements;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm089 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 89;
  private static final String DEFAULT_SORT = "defaultsort";
  private static final char COMMA = ',';
  private static final String SEPARATOR = ", ";
  private static final String SPACE = " ";
  private static final char HYPHEN = '-';
  private static final char SPACE_CHARACTER = ' ';
  private static final char OPENING_PARENTHESIS = '(';

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm089(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<Element> nestedElements = findNestedElements(analysis);
    return analysis.getFunctions().stream()
        .filter(function -> DEFAULT_SORT.equals(function.magicWord()))
        .flatMap(defaultSort -> analyze(analysis, nestedElements, defaultSort).stream())
        .toList();
  }

  private Optional<CheckError> analyze(
      final PageAnalysis analysis,
      final List<Element> nestedElements,
      final FunctionElement defaultSort) {
    final TemplateParameter sortKey = defaultSort.parameters().getFirst();
    final String value = sortKey.value();
    final int comma = findComma(nestedElements, sortKey);
    if (comma < 0
        || value.substring(0, comma).isBlank()
        || comma + 1 >= value.length()
        || !Character.isLetter(value.charAt(comma + 1))) {
      return Optional.empty();
    }
    final String text = analysis.getText();
    final String replacement =
        text.substring(defaultSort.begin(), sortKey.begin())
            + value.substring(0, comma).stripTrailing()
            + SEPARATOR
            + value.substring(comma + 1)
            + text.substring(sortKey.end(), defaultSort.end());
    final boolean automatic =
        analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id
            && isTitleSimilar(
                analysis, value.substring(0, comma).strip(), value.substring(comma + 1).strip());
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            defaultSort.begin(),
            defaultSort.end(),
            List.of(new Replacement(replacement, automatic))));
  }

  private static List<Element> findNestedElements(final PageAnalysis analysis) {
    return Stream.of(
            analysis.getTemplates(),
            analysis.getFunctions(),
            analysis.getParameters(),
            analysis.getComments())
        .flatMap(Collection::stream)
        .<Element>map(element -> element)
        .toList();
  }

  private static int findComma(
      final List<Element> nestedElements, final TemplateParameter sortKey) {
    int comma = sortKey.value().indexOf(COMMA);
    while (comma >= 0 && isNested(nestedElements, sortKey, sortKey.begin() + comma)) {
      comma = sortKey.value().indexOf(COMMA, comma + 1);
    }
    return comma;
  }

  private static boolean isNested(
      final List<Element> nestedElements, final TemplateParameter sortKey, final int index) {
    return nestedElements.stream()
        .anyMatch(
            element ->
                element.begin() >= sortKey.begin()
                    && element.begin() < index
                    && index < element.end());
  }

  private boolean isTitleSimilar(
      final PageAnalysis analysis, final String lastName, final String firstName) {
    final SortKeyReplacements replacements =
        SortKeyReplacements.of(
            checkWikiRepository.getConfiguration(analysis.getWiki()), analysis.getWiki());
    final String title = analysis.getPageTitle().text();
    return Stream.of(firstName + SPACE + lastName, firstName + lastName)
        .anyMatch(name -> isTitleSimilar(replacements, title, name));
  }

  private static boolean isTitleSimilar(
      final SortKeyReplacements replacements, final String title, final String name) {
    final String replacedTitle = replacements.replaceSpecialCharacters(title);
    final String replacedName = replacements.replaceSpecialCharacters(name);
    if (replacedTitle.equalsIgnoreCase(replacedName)) {
      return true;
    }
    final String spacedTitle = replacedTitle.replace(HYPHEN, SPACE_CHARACTER);
    final int parenthesis = spacedTitle.indexOf(OPENING_PARENTHESIS);
    final String baseTitle =
        parenthesis < 0 ? spacedTitle : spacedTitle.substring(0, parenthesis).strip();
    return baseTitle.equalsIgnoreCase(replacedName.replace(HYPHEN, SPACE_CHARACTER));
  }
}
