package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a056;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm056Test {

  private static final int ALGORITHM = 56;
  private static final String TITLE = "Lyon";

  @Autowired private CheckAlgorithm056 algorithm;

  @DisplayName("should report each kind of arrow, offering the matching Unicode arrows")
  @Test
  void reportArrows() {
    // GIVEN
    final String text = "A <--> B, C <– D, E <==> F, G <== H, I —> J, K ===> L";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<-->", "↔"),
            error(text, "<–", "←"),
            error(text, "<==>", "⇔"),
            error(text, "<==", "⇐"),
            error(text, "—>", "→"),
            error(text, "===>", "⇒"));
  }

  @DisplayName("should report every arrow of the table with its whole text")
  @Test
  void reportAllArrows() {
    // GIVEN
    final Map<String, String> arrows =
        Map.ofEntries(
            Map.entry("<--->", "↔"),
            Map.entry("<-->", "↔"),
            Map.entry("<->", "↔"),
            Map.entry("<–––>", "↔"),
            Map.entry("<––>", "↔"),
            Map.entry("<–>", "↔"),
            Map.entry("<———>", "↔"),
            Map.entry("<——>", "↔"),
            Map.entry("<—>", "↔"),
            Map.entry("<---", "←"),
            Map.entry("<--", "←"),
            Map.entry("<-", "←"),
            Map.entry("<–––", "←"),
            Map.entry("<––", "←"),
            Map.entry("<–", "←"),
            Map.entry("<———", "←"),
            Map.entry("<——", "←"),
            Map.entry("<—", "←"),
            Map.entry("<===>", "⇔"),
            Map.entry("<==>", "⇔"),
            Map.entry("<=>", "⇔"),
            Map.entry("<===", "⇐"),
            Map.entry("<==", "⇐"),
            Map.entry("<=", "⇐"),
            Map.entry("--->", "→"),
            Map.entry("-->", "→"),
            Map.entry("->", "→"),
            Map.entry("–––>", "→"),
            Map.entry("––>", "→"),
            Map.entry("–>", "→"),
            Map.entry("———>", "→"),
            Map.entry("——>", "→"),
            Map.entry("—>", "→"),
            Map.entry("===>", "⇒"),
            Map.entry("==>", "⇒"),
            Map.entry("=>", "⇒"));

    // WHEN
    final Map<String, List<CheckError>> errors =
        arrows.keySet().stream()
            .collect(Collectors.toMap(arrow -> arrow, arrow -> analyze("A " + arrow + " B")));

    // THEN
    Assertions.assertThat(errors)
        .allSatisfy(
            (arrow, pageErrors) ->
                Assertions.assertThat(pageErrors)
                    .singleElement()
                    .satisfies(
                        error -> {
                          Assertions.assertThat(error.begin()).isEqualTo(2);
                          Assertions.assertThat(error.end()).isEqualTo(2 + arrow.length());
                          Assertions.assertThat(error.replacements())
                              .first()
                              .extracting(Replacement::text)
                              .isEqualTo(arrows.get(arrow));
                        }));
  }

  @DisplayName("should offer the comparison signs for the shortest double arrows")
  @Test
  void reportComparisons() {
    // GIVEN
    final String text = "x <= 3 et y => 4";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "<=", "⇐", "≤"), error(text, "=>", "⇒", "≥"));
  }

  @DisplayName("should report the longest arrow, then continue after it")
  @Test
  void reportLongestArrow() {
    // GIVEN
    final String text = "A <----> B";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf('<');
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, begin, begin + 4, List.of(new Replacement("←", false))),
            new CheckError(ALGORITHM, begin + 4, begin + 6, List.of(new Replacement("→", false))));
  }

  @DisplayName("should not report arrows in comments, code and non-wiki tags")
  @Test
  void ignoreExcludedAreas() {
    // GIVEN
    final List<String> texts =
        List.of(
            "Texte <!-- A -> B --> fin",
            "<code>a -> b</code>",
            "<CODE>a <= b</CODE>",
            "<tt>a => b</tt>",
            "<nowiki>a <-> b</nowiki>",
            "<pre>a --> b</pre>",
            "<math>a \\Leftarrow b <= c</math>",
            "<chem>A -> B</chem>",
            "<ce>A <=> B</ce>",
            "<hiero>a<-b</hiero>",
            "<score>a -> b</score>",
            "<source>a -> b</source>",
            "<syntaxhighlight lang=\"java\">a -> b</syntaxhighlight>",
            "<timeline>a -> b</timeline>",
            "Texte - > fin");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(errors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
  }

  @DisplayName("should not report comparisons in the expression of expression functions")
  @Test
  void ignoreExpressions() {
    // GIVEN
    final String text =
        "{{#expr: 1 <= 2}} {{#IFEXPR: x >= 3 and y => 4|a -> b|c <- d}} {{#if: e <= f|g}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int comparison = text.indexOf("e <= f") + 2;
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "->", "→"),
            error(text, "<-", "←"),
            new CheckError(
                ALGORITHM,
                comparison,
                comparison + 2,
                List.of(new Replacement("⇐", false), new Replacement("≤", false))));
  }

  @DisplayName("should report arrows in wiki content tags and templates")
  @Test
  void reportInWikiContent() {
    // GIVEN
    final String text = "<ref>A -> B</ref> {{Modèle|C <- D}} <small>E <-> F</small>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "->", "→"), error(text, "<-", "←"), error(text, "<->", "↔"));
  }

  @DisplayName("should offer an automatic removal of an empty name attribute ending a reference")
  @Test
  void reportEmptyReferenceName() {
    // GIVEN
    final String text = "Texte<ref name=>Source</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                text.indexOf(" name"),
                text.indexOf("Source"),
                List.of(new Replacement(">", true))));
  }

  @DisplayName("should offer a manual removal of other empty attributes ending a tag")
  @Test
  void reportOtherEmptyAttributes() {
    // GIVEN
    final String reference = "Texte<ref group=>Source</ref>";
    final String span = "Texte<span name=>Source</span>";

    // WHEN
    final List<CheckError> referenceErrors = analyze(reference);
    final List<CheckError> spanErrors = analyze(span);

    // THEN
    Assertions.assertThat(referenceErrors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                reference.indexOf(" group"),
                reference.indexOf("Source"),
                List.of(new Replacement(">", false))));
    Assertions.assertThat(spanErrors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                span.indexOf(" name"),
                span.indexOf("Source"),
                List.of(new Replacement(">", false))));
  }

  @DisplayName("should report as an arrow a => not ending a tag right after an attribute name")
  @Test
  void reportArrowWithoutAttributeName() {
    // GIVEN
    final List<String> texts =
        List.of(
            "Texte<ref name=\"a\"=>Source</ref>",
            "Texte<ref =>Source</ref>",
            "Texte<ref name=\"a\"x=>Source</ref>",
            "Texte<small>A</small> b=> c");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(errors)
        .zipSatisfy(
            texts,
            (pageErrors, text) -> {
              final int begin = text.indexOf("=>");
              Assertions.assertThat(pageErrors)
                  .containsExactly(
                      new CheckError(
                          ALGORITHM,
                          begin,
                          begin + 2,
                          List.of(new Replacement("⇒", false), new Replacement("≥", false))));
            });
  }

  @DisplayName("should report as an arrow a longer arrow ending a tag after an attribute name")
  @Test
  void reportLongerArrowEndingTag() {
    // GIVEN
    final String text = "Texte<ref name==>Source</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf("==>");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, begin, begin + 3, List.of(new Replacement("⇒", false))));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(TITLE, text));
  }

  private static CheckError error(
      final String text, final String arrow, final String... replacements) {
    final int begin = text.indexOf(" " + arrow + " ") + 1;
    return new CheckError(
        ALGORITHM,
        begin,
        begin + arrow.length(),
        Arrays.stream(replacements)
            .map(replacement -> new Replacement(replacement, false))
            .toList());
  }
}
