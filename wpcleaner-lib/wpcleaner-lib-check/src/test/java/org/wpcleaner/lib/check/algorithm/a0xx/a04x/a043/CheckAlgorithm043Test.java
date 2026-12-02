package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a043;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm043Test {

  private static final int ALGORITHM = 43;

  @Autowired private CheckAlgorithm043 algorithm;

  @DisplayName("should suggest closing a template ended by a single curly bracket")
  @Test
  void singleCurlyBracket() {
    // GIVEN
    final String text = "a {{b|c} d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{b|c}", List.of(new Replacement("{{b|c}}", false))));
  }

  @DisplayName("should report a template ended by a single curly bracket inside a function")
  @Test
  void singleCurlyBracketInsideFunction() {
    // GIVEN
    final String text = "a {{#if:b|{{c}|d}} }} e";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{c}", List.of(new Replacement("{{c}}", false))));
  }

  @DisplayName("should suggest an external link for a URL ended by a single curly bracket")
  @Test
  void singleCurlyBracketWithUrl() {
    // GIVEN
    final String text = "a {{HTTPS://example.org b} c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "{{HTTPS://example.org b}",
                List.of(
                    new Replacement("{{HTTPS://example.org b}}", false),
                    new Replacement("[HTTPS://example.org b]", false))));
  }

  @DisplayName("should suggest a template or an internal link when ended by square brackets")
  @ParameterizedTest
  @ValueSource(strings = {"{{b]]", "{{b]"})
  void squareBrackets(final String found) {
    // GIVEN
    final String text = "a " + found + " c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                found,
                List.of(new Replacement("{{b}}", false), new Replacement("[[b]]", false))));
  }

  @DisplayName("should suggest deleting the brackets when no end is found")
  @ParameterizedTest
  @ValueSource(strings = {"a {{b\nc", "a {{b [[c]] d", "a {{b {{c}} d", "a {{b"})
  void noEnd(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{", List.of(new Replacement("", false))));
  }

  @DisplayName("should not report templates, functions, parameters and closed invalid templates")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a {{b|c}} d",
        "a {{b\n|c}} d",
        "a {{#if:b\n|c}} d",
        "a {{PAGENAME}} d",
        "a {{{b|c}}} d",
        "a {{{b} d",
        "a {{{{b}}}} d",
        "a {{<b>}} d"
      })
  void notReported(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report brackets in comments, non wiki tags, categories and tags")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a <!-- {{b} --> c",
        "a <nowiki>{{b}</nowiki> c",
        "a <math>{{b}</math> c",
        "a <syntaxhighlight>{{b}</syntaxhighlight> c",
        "a [[Category:{{b}]] c",
        "a <span title=\"{{b}\">c</span> d"
      })
  void ignoredAreas(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report brackets in wiki tags")
  @Test
  void wikiTag() {
    // GIVEN
    final String text = "a <small>{{b}</small> c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{b}", List.of(new Replacement("{{b}}", false))));
  }

  @DisplayName("should limit the search for an end to the enclosing reference")
  @Test
  void enclosingReference() {
    // GIVEN
    final String text = "a <ref>{{b</ref>} c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{", List.of(new Replacement("", false))));
  }

  @DisplayName("should not limit the search for an end to references outside the brackets")
  @Test
  void referencesOutside() {
    // GIVEN
    final String text = "a <ref>b</ref> {{c <ref>d</ref>} e";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text, "{{c <ref>d</ref>}", List.of(new Replacement("{{c <ref>d</ref>}}", false))));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private static CheckError error(
      final String text, final String found, final List<Replacement> replacements) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), replacements);
  }
}
