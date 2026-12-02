package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a047;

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
class CheckAlgorithm047Test {

  private static final int ALGORITHM = 47;
  private static final String ARTICLE = "Paris";

  @Autowired private CheckAlgorithm047 algorithm;

  @DisplayName("should not report correctly opened elements")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a {{b}} c",
        "a {{b|c}} d",
        "a {{b|{{c}}}} d",
        "a {{#if:b|c}} d",
        "a {{#if:b|{{c}}}} d",
        "a {{{b}}} c",
        "a {{{b|c}}} d",
        "a {{{b|[[c]]}}} d",
        "a {{b|{{{c}}}}} d",
        "{{a|\n{|\n|b\n|}}}",
        "{|\n|a\n|}}",
        "a [http://example.org/{{b}} c] d",
      })
  void correctElements(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore braces in areas without wiki syntax")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a <!-- b}} --> c",
        "a <nowiki>b}}</nowiki> c",
        "a <pre>b}}</pre> c",
        "a <math>b}}</math> c",
        "a <syntaxhighlight lang=\"text\">b}}</syntaxhighlight> c",
        "a <span title=\"b}}\">c</span> d",
        "a [[Category:B}}]] c",
      })
  void ignoredAreas(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should suggest deleting braces without an opening on the line")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a {b\nc}} d",
        "a [[b]] c}} d",
        "a {{b}} c}} d",
        "a {{b}}}} c",
        "a b}} [http://example.org c] d",
        "a http://example.org/b}}c d"
      })
  void deletion(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text));
  }

  @DisplayName("should report extra braces after a parameter")
  @Test
  void deletionAfterParameter() {
    // GIVEN
    final String text = "a {{{b}}}}} c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text));
  }

  @DisplayName("should report braces outside the main namespace")
  @Test
  void otherNamespace() {
    // GIVEN
    final String text = "a b}} c";

    // WHEN
    final List<CheckError> errors = analyze("User:Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text));
  }

  @DisplayName("should report each extra pair of braces")
  @Test
  void severalErrors() {
    // GIVEN
    final String text = "a b}} c}}}} d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 3, 5, deletion()),
            new CheckError(ALGORITHM, 7, 9, deletion()),
            new CheckError(ALGORITHM, 9, 11, deletion()));
  }

  @DisplayName("should suggest a template for a single opening brace")
  @Test
  void singleCurlyBracket() {
    // GIVEN
    final String text = "a {b|c}} d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{b|c}}", List.of(new Replacement("{{b|c}}", false))));
  }

  @DisplayName("should not report braces after double opening braces")
  @Test
  void doubleCurlyBracket() {
    // GIVEN
    final String text = "a {{b<c}} d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should suggest a template or an internal link for square opening brackets")
  @ParameterizedTest
  @ValueSource(strings = {"[[b|c}}", "[b|c}}"})
  void squareBrackets(final String found) {
    // GIVEN
    final String text = "a " + found + " d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                found,
                List.of(new Replacement("{{b|c}}", false), new Replacement("[[b|c]]", false))));
  }

  @DisplayName("should limit the search for an opening to the enclosing reference")
  @Test
  void enclosingReference() {
    // GIVEN
    final String text = "a {b <ref>c}}</ref> d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text));
  }

  @DisplayName("should not limit the search for an opening to references outside the braces")
  @Test
  void referencesOutside() {
    // GIVEN
    final String text = "a {b <ref>c</ref> d}} e";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "{b <ref>c</ref> d}}",
                List.of(new Replacement("{{b <ref>c</ref> d}}", false))));
  }

  @DisplayName("should suggest encoding braces in the target of an external link")
  @Test
  void externalLink() {
    // GIVEN
    final String text = "a [http://example.org/{b}}c  d}] f";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[http://example.org/{b}}c  d}]",
                List.of(new Replacement("[http://example.org/%7Bb%7D%7Dc  d}]", false))));
  }

  @DisplayName("should keep templates when encoding braces in the target of an external link")
  @Test
  void externalLinkWithTemplate() {
    // GIVEN
    final String text = "a [http://example.org/{{b}}c}} d] e";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[http://example.org/{{b}}c}} d]",
                List.of(new Replacement("[http://example.org/{{b}}c%7D%7D d]", false))));
  }

  @DisplayName("should search an opening for braces in the text of an external link")
  @Test
  void externalLinkText() {
    // GIVEN
    final String text = "a [http://example.org b}}] c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[http://example.org b}}",
                List.of(
                    new Replacement("{{http://example.org b}}", false),
                    new Replacement("[[http://example.org b]]", false))));
  }

  private List<CheckError> analyze(final String text) {
    return analyze(ARTICLE, text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static List<Replacement> deletion() {
    return List.of(new Replacement("", false));
  }

  private static CheckError closingError(final String text) {
    final int begin = text.lastIndexOf("}}");
    return new CheckError(ALGORITHM, begin, begin + 2, deletion());
  }

  private static CheckError error(
      final String text, final String found, final List<Replacement> replacements) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), replacements);
  }
}
