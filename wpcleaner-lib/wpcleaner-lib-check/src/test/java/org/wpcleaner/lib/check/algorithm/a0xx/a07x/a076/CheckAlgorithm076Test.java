package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a076;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm076Test {

  private static final int ALGORITHM = 76;

  @Autowired private CheckAlgorithm076 algorithm;

  @DisplayName("should report an internal link with an encoded space and replace it with a space")
  @Test
  void internalLink() {
    // GIVEN
    final String link = "[[Paris%20Saint-Germain]]";
    final String text = "Texte " + link + " fin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(link);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + link.length(),
                List.of(new Replacement("[[Paris Saint-Germain]]", true))));
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "[[Paris%20Saint-Germain|PSG]];[[Paris Saint-Germain|PSG]]",
        "[[Gare%20de%20Lyon|gare]];[[Gare de Lyon|gare]]",
        "[[Paris#Histoire%20ancienne|histoire]];[[Paris#Histoire ancienne|histoire]]",
        "[[Paris#Histoire%20ancienne]];[[Paris#Histoire ancienne]]",
        "[[:Catégorie:Ville%20de%20France]];[[:Catégorie:Ville de France]]",
        "[[Paris%20Nord|Paris Nord]];[[Paris Nord]]"
      })
  @DisplayName("should replace encoded spaces in the target and the anchor, keeping text and colon")
  @ParameterizedTest
  void internalLinkReplacement(final String text, final String replacement) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, text.length(), List.of(new Replacement(replacement, true))));
  }

  @DisplayName("should keep the text when the wiki's link trail doesn't contain its last letters")
  @Test
  void internalLinkWithWikiLinkTrail() {
    // GIVEN
    final String text = "[[Paris%20Nord|Paris Nordé]]";

    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis(PageAnalysisTestFactory.ENGLISH_WIKI, text));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                text.length(),
                List.of(new Replacement("[[Paris Nord|Paris Nordé]]", true))));
  }

  @DisplayName("should report an external link with an encoded space between double brackets")
  @ParameterizedTest
  @ValueSource(strings = {"[http://example.com/a%20b]", "[http://example.com/a%20b Exemple]"})
  void externalLinkInDoubleBrackets(final String externalLink) {
    // GIVEN
    final String link = "[" + externalLink + "]";
    final String text = "Texte " + link + " fin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(link);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + link.length(),
                List.of(new Replacement(externalLink, true))));
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "[[Fichier:Vue%20de%20Lyon.jpg|vignette|Vue de Lyon]];[[Fichier:Vue de Lyon.jpg|vignette|Vue de Lyon]]",
        "[[File:Vue%20de%20Lyon.jpg]];[[File:Vue de Lyon.jpg]]",
        "[[Fichier:Vue%20de%20Lyon.jpg|vignette|Vue%20de Lyon]];[[Fichier:Vue de Lyon.jpg|vignette|Vue%20de Lyon]]"
      })
  @DisplayName("should report an image with an encoded space in its name, keeping its parameters")
  @ParameterizedTest
  void image(final String text, final String replacement) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, text.length(), List.of(new Replacement(replacement, true))));
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "[[:en:Eiffel%20Tower|Eiffel tower]];[[:en:Eiffel Tower|Eiffel tower]]",
        "[[wikt:messe%20de%20suffrage]];[[wikt:messe de suffrage]]",
        "[[:en:Rome#Early%20history|Rome]];[[:en:Rome#Early history|Rome]]"
      })
  @DisplayName("should report an interwiki link with an encoded space in its target or anchor")
  @ParameterizedTest
  void interwikiLink(final String text, final String replacement) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, text.length(), List.of(new Replacement(replacement, true))));
  }

  @DisplayName("should not report links without encoded space in their target")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Paris Saint-Germain]]",
        "[[Paris|Paris%20Saint-Germain]]",
        "[[Paris%2FNord]]",
        "[[Fichier:Vue de Lyon.jpg|vignette|Vue%20de Lyon]]",
        "[[:en:Rome|Rome%20antique]]",
        "[http://example.com/a%20b]",
        "[http://example.com/a%20b Exemple]",
        "http://example.com/a%20b",
        "[[http://example.com/ab]]",
        "[[http://example.com/ab Exemple%20b]]",
        "<nowiki>[[Paris%20Saint-Germain]]</nowiki>",
        "<!-- [[Paris%20Saint-Germain]] -->"
      })
  void notReported(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(text));
  }
}
