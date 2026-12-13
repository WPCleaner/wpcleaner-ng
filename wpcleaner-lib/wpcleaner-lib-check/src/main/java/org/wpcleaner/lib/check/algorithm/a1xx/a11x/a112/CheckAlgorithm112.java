package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeAreas.AttributeArea;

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
                area.attributes().stream()
                    .filter(attribute -> !isPreprocessed(attribute, preprocessorElements))
                    .flatMap(attribute -> analyzeAttribute(text, area, attribute)))
        .sorted(Element.COMPARATOR)
        .toList();
  }

  private static boolean isPreprocessed(
      final TagAttribute attribute, final List<Element> preprocessorElements) {
    return preprocessorElements.stream()
        .anyMatch(
            element -> element.begin() <= attribute.begin() && attribute.begin() < element.end());
  }

  private static Stream<CheckError> analyzeAttribute(
      final String text, final AttributeArea area, final TagAttribute attribute) {
    final String name = attribute.name().toLowerCase(Locale.ROOT);
    if (BAD_ATTRIBUTES.contains(name)
        || (area.generatedIds() && ID.equals(name) && isGeneratedId(attribute.value()))) {
      return Stream.of(AttributeRemoval.remove(text, area, attribute, true));
    }
    if (STYLE.equals(name)) {
      return StyleDeclarations.analyze(text, area, attribute);
    }
    return Stream.empty();
  }

  private static boolean isGeneratedId(@Nullable final String value) {
    if (value == null) {
      return false;
    }
    final String id = value.strip();
    return GENERATED_ID_PREFIXES.stream().anyMatch(id::startsWith)
        || NUMERIC_ID.matcher(id).matches();
  }
}
