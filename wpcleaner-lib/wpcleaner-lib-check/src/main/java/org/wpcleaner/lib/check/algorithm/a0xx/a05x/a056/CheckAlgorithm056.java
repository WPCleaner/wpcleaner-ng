package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a056;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.IgnoredAreas;
import org.wpcleaner.lib.check.algorithm.NextCharacterFinder;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

@Component
public class CheckAlgorithm056 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 56;
  private static final Set<String> IGNORED_TAGS =
      Set.of(HtmlTagType.CODE.getNormalizedName(), "tt");
  private static final Set<String> EXPRESSION_FUNCTIONS = Set.of("expr", "ifexpr");
  private static final String ATTRIBUTE_ARROW = "=>";
  private static final String NAME_ATTRIBUTE = "name";
  private static final List<Arrow> ARROWS =
      List.of(
          new Arrow("<--->", "↔"),
          new Arrow("<-->", "↔"),
          new Arrow("<->", "↔"),
          new Arrow("<–––>", "↔"),
          new Arrow("<––>", "↔"),
          new Arrow("<–>", "↔"),
          new Arrow("<———>", "↔"),
          new Arrow("<——>", "↔"),
          new Arrow("<—>", "↔"),
          new Arrow("<---", "←"),
          new Arrow("<--", "←"),
          new Arrow("<-", "←"),
          new Arrow("<–––", "←"),
          new Arrow("<––", "←"),
          new Arrow("<–", "←"),
          new Arrow("<———", "←"),
          new Arrow("<——", "←"),
          new Arrow("<—", "←"),
          new Arrow("<===>", "⇔"),
          new Arrow("<==>", "⇔"),
          new Arrow("<=>", "⇔"),
          new Arrow("<===", "⇐"),
          new Arrow("<==", "⇐"),
          new Arrow("<=", "⇐", "≤"),
          new Arrow("--->", "→"),
          new Arrow("-->", "→"),
          new Arrow("->", "→"),
          new Arrow("–––>", "→"),
          new Arrow("––>", "→"),
          new Arrow("–>", "→"),
          new Arrow("———>", "→"),
          new Arrow("——>", "→"),
          new Arrow("—>", "→"),
          new Arrow("===>", "⇒"),
          new Arrow("==>", "⇒"),
          new Arrow(ATTRIBUTE_ARROW, "⇒", "≥"));
  private static final Map<Character, List<Arrow>> ARROWS_BY_FIRST_CHARACTER =
      Map.copyOf(ARROWS.stream().collect(Collectors.groupingBy(arrow -> arrow.text().charAt(0))));
  private static final String ARROW_FIRST_CHARACTERS =
      ARROWS_BY_FIRST_CHARACTER.keySet().stream()
          .map(String::valueOf)
          .collect(Collectors.joining());

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final List<CheckError> errors = new ArrayList<>();
    final IgnoredAreas ignoredAreas = findIgnoredAreas(analysis);
    final NextCharacterFinder candidates = new NextCharacterFinder(text, ARROW_FIRST_CHARACTERS);
    int index = candidates.next(0);
    while (index < text.length()) {
      final Optional<Arrow> arrow = findArrow(text, index);
      if (arrow.isPresent()) {
        if (!ignoredAreas.contains(index)) {
          errors.add(createError(analysis, index, arrow.get()));
        }
        index = candidates.next(index + arrow.get().text().length());
      } else {
        index = candidates.next(index + 1);
      }
    }
    return errors;
  }

  private static Optional<Arrow> findArrow(final String text, final int index) {
    for (final Arrow arrow :
        ARROWS_BY_FIRST_CHARACTER.getOrDefault(text.charAt(index), List.of())) {
      if (text.startsWith(arrow.text(), index)) {
        return Optional.of(arrow);
      }
    }
    return Optional.empty();
  }

  private static IgnoredAreas findIgnoredAreas(final PageAnalysis analysis) {
    return new IgnoredAreas(
        new TextExclusions(
            Stream.concat(TextExclusions.of(analysis).areas().stream(), findExpressions(analysis))
                .toList()),
        analysis.getCompleteTags().stream()
            .filter(tag -> IGNORED_TAGS.contains(tag.startTag().normalizedName()))
            .map(Element.class::cast)
            .toList());
  }

  private static Stream<TextExclusions.Area> findExpressions(final PageAnalysis analysis) {
    return analysis.getFunctions().stream()
        .filter(function -> EXPRESSION_FUNCTIONS.contains(function.magicWord()))
        .flatMap(function -> function.parameters().stream().limit(1))
        .map(expression -> new TextExclusions.Area(expression.begin(), expression.end()));
  }

  private static CheckError createError(
      final PageAnalysis analysis, final int index, final Arrow arrow) {
    final int end = index + arrow.text().length();
    if (ATTRIBUTE_ARROW.equals(arrow.text())) {
      final Optional<CheckError> attributeError = createAttributeError(analysis, index, end);
      if (attributeError.isPresent()) {
        return attributeError.get();
      }
    }
    return new CheckError(
        ALGORITHM_NUMBER,
        index,
        end,
        arrow.replacements().stream()
            .map(replacement -> new Replacement(replacement, false))
            .toList());
  }

  private static Optional<CheckError> createAttributeError(
      final PageAnalysis analysis, final int index, final int end) {
    final String text = analysis.getText();
    final Optional<TagElement> tag =
        analysis.getTags().stream().filter(candidate -> candidate.end() == end).findFirst();
    if (tag.isEmpty()) {
      return Optional.empty();
    }
    int nameBegin = index;
    while (nameBegin > 0 && Character.isLetter(text.charAt(nameBegin - 1))) {
      nameBegin--;
    }
    final int spaceIndex = nameBegin - 1;
    if (nameBegin == index || text.charAt(spaceIndex) != ' ') {
      return Optional.empty();
    }
    final boolean refName =
        tag.get().type().filter(WikiTagType.REF::equals).isPresent()
            && NAME_ATTRIBUTE.equals(text.substring(nameBegin, index));
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            spaceIndex,
            end,
            List.of(new Replacement(String.valueOf(TagElement.TOKEN_END), refName))));
  }

  private record Arrow(String text, List<String> replacements) {

    private Arrow(final String text, final String... replacements) {
      this(text, Stream.of(replacements).toList());
    }
  }
}
