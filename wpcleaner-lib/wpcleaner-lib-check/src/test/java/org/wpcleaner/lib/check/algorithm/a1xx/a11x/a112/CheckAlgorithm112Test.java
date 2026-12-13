package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm112Test {

  private static final String TITLE = "Page";

  @Autowired private CheckAlgorithm112 algorithm;

  @DisplayName("should remove bad attributes from any tag")
  @Test
  void removeBadAttributes() {
    // GIVEN
    final List<String> texts =
        List.of(
            "<span contenteditable=\"false\">a</span>",
            "<span class=\"x\" data-cx-draft='1'>a</span>",
            "<p DATA-SOURCE=12 class=\"x\">a</p>",
            "<span data-cx-state=\"a\" />",
            "<span data-cx-weight>a</span>",
            "<div contenteditable=true/>");

    // WHEN
    final List<String> fixed = texts.stream().map(this::fix).toList();

    // THEN
    Assertions.assertThat(fixed)
        .containsExactly(
            "<span>a</span>",
            "<span class=\"x\">a</span>",
            "<p class=\"x\">a</p>",
            "<span />",
            "<span>a</span>",
            "<div/>");
  }

  @DisplayName("should remove generated identifiers from some tags")
  @Test
  void removeGeneratedIds() {
    // GIVEN
    final List<String> reported =
        List.of(
            "<div id=\"mw12\">a</div>",
            "<center id=\"cx3\">a</center>",
            "<small class=\"x\" id=\"123\">a</small>",
            "<div id=\" mw1 \">a</div>",
            "<div {{X}} id=\"mw1\">a</div>");
    final List<String> ignored =
        List.of(
            "<span id=\"mw12\">a</span>",
            "<div id=\"section\">a</div>",
            "<div id=\"\">a</div>",
            "<div id>a</div>",
            "<div data-id=\"mw1\">a</div>",
            "<div {{X| id=\"mw1\"}}>a</div>",
            "<!-- <div id=\"mw12\">a</div> -->",
            "<nowiki><div id=\"mw12\">a</div></nowiki>");

    // WHEN
    final List<String> fixed = reported.stream().map(this::fix).toList();
    final List<List<CheckError>> ignoredErrors = ignored.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(fixed)
        .containsExactly(
            "<div>a</div>",
            "<center>a</center>",
            "<small class=\"x\">a</small>",
            "<div>a</div>",
            "<div {{X}}>a</div>");
    Assertions.assertThat(ignoredErrors)
        .allSatisfy(errors -> Assertions.assertThat(errors).isEmpty());
  }

  @DisplayName("should remove generated identifiers and bad attributes from tables")
  @Test
  void removeTableAttributes() {
    // GIVEN
    final String text =
        """
        {| class="wikitable" id="mw1"
        |+ id="mw2" | Caption
        |- id="mw3" style="color:red"
        ! id="4" | A !! class="x" contenteditable="true" | B
        |-
        | id="mwAB" | C || D || data-source="x"|E
        | style="x" | id="mw5"
        | {{Template|id="mw6"}} | F
        |-- id="mw7"
        | id="mw8" class="y" | <span contenteditable>G</span>
        |}""";

    // WHEN
    final String fixed = fix(text);

    // THEN
    Assertions.assertThat(fixed)
        .isEqualTo(
            """
            {| class="wikitable"
            |+ Caption
            |- style="color:red"
            ! A !! class="x" | B
            |-
            | C || D ||E
            | style="x" | id="mw5"
            | {{Template|id="mw6"}} | F
            |--
            | class="y" | <span>G</span>
            |}""");
  }

  @DisplayName("should remove deprecated properties when the standard one is declared")
  @Test
  void removeDeprecatedProperties() {
    // GIVEN
    final List<String> texts =
        List.of(
            "<div style=\"-moz-border-radius: 3px; border-radius: 3px\">a</div>",
            "<div style=\"border-radius: 3px; -webkit-border-radius: 3px\">a</div>",
            "<div style=\"border-radius: 3px; -webkit-border-radius: 3px;\">a</div>",
            "<div style=\"color: red; -moz-box-shadow: 1px; box-shadow: 1px;\">a</div>",
            "<div style=\"Column-Count: 2; -MOZ-COLUMN-COUNT : 2\">a</div>",
            "{| style=\"border-radius:1em;-moz-border-radius:1em\"\n|a\n|}");

    // WHEN
    final List<String> fixed = texts.stream().map(this::fix).toList();

    // THEN
    Assertions.assertThat(fixed)
        .containsExactly(
            "<div style=\"border-radius: 3px\">a</div>",
            "<div style=\"border-radius: 3px;\">a</div>",
            "<div style=\"border-radius: 3px;\">a</div>",
            "<div style=\"color: red; box-shadow: 1px;\">a</div>",
            "<div style=\"Column-Count: 2;\">a</div>",
            "{| style=\"border-radius:1em;\"\n|a\n|}");
  }

  @DisplayName("should suggest the standard property when it isn't declared")
  @Test
  void renameDeprecatedProperties() {
    // GIVEN
    final String text =
        "<div style=\"-moz-border-radius-topleft: 3px; -webkit-column-width:10em;"
            + " -moz-column-gap :1em ;\">a</div>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int first = text.indexOf("-moz-border");
    final int second = text.indexOf("-webkit");
    final int third = text.indexOf("-moz-column");
    Assertions.assertThat(errors)
        .containsExactly(
            error(first, first + 31, "border-top-left-radius: 3px", false),
            error(second, second + 25, "column-width:10em", false),
            error(third, third + 20, "column-gap :1em", false));
  }

  @DisplayName("should remove the style attribute when its only declaration is removed")
  @Test
  void removeStyleAttribute() {
    // GIVEN
    final List<String> texts =
        List.of(
            "<div class=\"x\" style=\"background: -MOZ-LINEAR-GRADIENT(top, red, blue)\">a</div>",
            "{|\n| style=\"background:-moz-linear-gradient(top, red, blue);\" | a\n|}");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    final String first = texts.getFirst();
    final int begin = first.indexOf(" style");
    Assertions.assertThat(errors)
        .containsExactly(
            List.of(error(begin, first.indexOf('>'), "", false)), List.of(error(4, 63, "", false)));
  }

  @DisplayName("should analyze styles between backslash-escaped quotes")
  @Test
  void analyzeEscapedQuotes() {
    // GIVEN
    final List<String> texts =
        List.of(
            "<div style=\\\"-moz-box-shadow: 1px\\\">a</div>",
            "<div class=\"x\" style=\\\"background: -moz-linear-gradient(top, red)\\\">a</div>");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    final int property = texts.getFirst().indexOf("-moz");
    final String second = texts.get(1);
    Assertions.assertThat(errors)
        .containsExactly(
            List.of(error(property, property + 20, "box-shadow: 1px", false)),
            List.of(error(second.indexOf(" style"), second.indexOf('>'), "", false)));
  }

  @DisplayName("should keep standard attributes and styles")
  @Test
  void ignoreStandardAttributes() {
    // GIVEN
    final List<String> texts =
        List.of(
            "<div class=\"data-source\" style=\"border-radius: 3px; column-count: 2\">a</div>",
            "<div style=\"background: linear-gradient(top, red, blue); x-moz-box-shadow: 1px\">a</div>",
            "<div style=\"-moz-box-shadow\">a</div>",
            "{|\n| a contenteditable=true\n|}",
            "{|\n|+ contenteditable=true\n|a\n|}",
            "<!--\n{| id=\"mw1\"\n| id=\"mw2\" | a\n|}\n-->",
            "<pre>\n{| id=\"mw1\"\n| id=\"mw2\" | a\n|}\n</pre>",
            "<math>\n{| id=\"mw1\"\n|}\n</math>",
            "{| class=x <!-- contenteditable=true -->\n| <!-- id=\"mw2\" --> class=x | a\n|}",
            "Text contenteditable=\"true\" id=\"mw1\" style=\"-moz-box-shadow: 1px\"");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(errors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
  }

  private static CheckError error(
      final int begin, final int end, final String replacement, final boolean automatic) {
    return new CheckError(
        CheckAlgorithm112.ALGORITHM_NUMBER,
        begin,
        end,
        List.of(new Replacement(replacement, automatic)));
  }

  private List<CheckError> analyze(final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(TITLE, text);
    return algorithm.analyze(analysis);
  }

  private String fix(final String text) {
    final List<CheckError> errors = analyze(text);
    Assertions.assertThat(errors)
        .allSatisfy(
            error ->
                Assertions.assertThat(error.replacements())
                    .singleElement()
                    .extracting(Replacement::automatic)
                    .isEqualTo(true));
    final StringBuilder fixed = new StringBuilder(text);
    errors
        .reversed()
        .forEach(
            error ->
                fixed.replace(error.begin(), error.end(), error.replacements().getFirst().text()));
    return fixed.toString();
  }
}
