package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeAreas.AttributeArea;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeScanner.Attribute;

@Component
public class CheckAlgorithm112 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 112;

  private static final Set<String> BAD_ATTRIBUTES =
      Set.of("contenteditable", "data-cx-draft", "data-cx-state", "data-cx-weight", "data-source");
  private static final String ID = "id";
  private static final String STYLE = "style";
  private static final List<String> GENERATED_ID_PREFIXES = List.of("mw", "cx");
  private static final Pattern NUMERIC_ID = Pattern.compile("[\\d\\s]+");

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final List<Element> preprocessorElements =
        Stream.of(analysis.getTemplates(), analysis.getFunctions(), analysis.getParameters())
            .<Element>flatMap(List::stream)
            .toList();
    return AttributeAreas.find(analysis)
        .flatMap(
            area ->
                AttributeScanner.scan(text, area).stream()
                    .filter(attribute -> !isPreprocessed(attribute, preprocessorElements))
                    .flatMap(attribute -> analyzeAttribute(text, area, attribute)))
        .sorted(Element.COMPARATOR)
        .toList();
  }

  private static boolean isPreprocessed(
      final Attribute attribute, final List<Element> preprocessorElements) {
    return preprocessorElements.stream()
        .anyMatch(
            element -> element.begin() <= attribute.begin() && attribute.begin() < element.end());
  }

  private static Stream<CheckError> analyzeAttribute(
      final String text, final AttributeArea area, final Attribute attribute) {
    if (BAD_ATTRIBUTES.contains(attribute.name())
        || (area.generatedIds()
            && ID.equals(attribute.name())
            && isGeneratedId(attribute.value(text)))) {
      return Stream.of(AttributeRemoval.remove(text, area, attribute, true));
    }
    if (STYLE.equals(attribute.name())) {
      return StyleDeclarations.analyze(text, area, attribute);
    }
    return Stream.empty();
  }

  private static boolean isGeneratedId(final String value) {
    final String id = value.strip();
    return GENERATED_ID_PREFIXES.stream().anyMatch(id::startsWith)
        || NUMERIC_ID.matcher(id).matches();
  }
}
