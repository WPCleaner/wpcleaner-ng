package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a080;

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
import org.wpcleaner.lib.check.Suggestion;

@CheckSpringBootTest
class CheckAlgorithm080Test {

  private static final int ALGORITHM = 80;
  private static final String URL = "https://example.com/page";
  private static final String OTHER_URL = "https://example.org/autre";

  @Autowired private CheckAlgorithm080 algorithm;

  @DisplayName("should report an external link with a line break in its description")
  @Test
  void lineBreakInDescription() {
    // GIVEN
    final String reported = "[" + URL + " Titre\n  suite]";
    final String text = "Texte " + reported + " fin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    assertSingleError(
        text,
        errors,
        reported,
        List.of("[" + URL + " Titre suite]", "[" + URL + " Titre]\n  suite]"));
  }

  @DisplayName("should report an external link with a line break right after the URL")
  @Test
  void lineBreakAfterUrl() {
    // GIVEN
    final String reported = "[" + URL + "\nTitre]";

    // WHEN
    final List<CheckError> errors = analyze(reported);

    // THEN
    assertSingleError(
        reported, errors, reported, List.of("[" + URL + " Titre]", "[" + URL + "]\nTitre]"));
  }

  @DisplayName("should suggest closing the link before the line break when there is no bracket")
  @Test
  void lineBreakWithoutClosingBracket() {
    // GIVEN
    final String reported = "[" + URL + " Titre";
    final String text = "Texte " + reported + " \nsuite du texte";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    assertSingleError(text, errors, reported, List.of("[" + URL + " Titre]"));
  }

  @DisplayName("should report a link not closed before the end of its reference")
  @Test
  void unclosedLinkInReference() {
    // GIVEN
    final String reported = "[" + URL + " Titre";
    final String text = "<ref>" + reported + " </ref> texte]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    assertSingleError(text, errors, reported, List.of("[" + URL + " Titre]"));
  }

  @DisplayName("should report a link with a line break not closed before the end of its reference")
  @Test
  void lineBreakInReference() {
    // GIVEN
    final String reported = "[" + URL + " Titre\nsuite";
    final String text = "<ref name=\"a\">" + reported + "\n</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    assertSingleError(
        text, errors, reported, List.of("[" + URL + " Titre suite]", "[" + URL + " Titre]\nsuite"));
  }

  @DisplayName("should offer a single suggestion when the line break ends the reference")
  @Test
  void lineBreakAtEndOfReference() {
    // GIVEN
    final String reported = "[" + URL + " Titre";
    final String text = "<ref>" + reported + "\n</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    assertSingleError(text, errors, reported, List.of("[" + URL + " Titre]"));
  }

  @DisplayName("should stop at the next external link")
  @ParameterizedTest
  @ValueSource(strings = {"[" + OTHER_URL + " Autre]", OTHER_URL})
  void nextExternalLink(final String nextLink) {
    // GIVEN
    final String reported = "[" + URL + " Titre\nsuite";
    final String text = reported + " " + nextLink + " fin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    assertSingleError(
        text, errors, reported, List.of("[" + URL + " Titre suite]", "[" + URL + " Titre]\nsuite"));
  }

  @DisplayName("should report a link not closed before the next external link")
  @Test
  void unclosedLinkBeforeNextExternalLink() {
    // GIVEN
    final String reported = "[" + URL + " Titre";
    final String text = reported + " " + OTHER_URL + " fin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    assertSingleError(text, errors, reported, List.of("[" + URL + " Titre]"));
  }

  @DisplayName("should keep internal links in the description")
  @Test
  void internalLinkInDescription() {
    // GIVEN
    final String reported = "[" + URL + " Titre [[Lien]]\nsuite]";

    // WHEN
    final List<CheckError> errors = analyze(reported);

    // THEN
    assertSingleError(
        reported,
        errors,
        reported,
        List.of("[" + URL + " Titre [[Lien]] suite]", "[" + URL + " Titre [[Lien]]]\nsuite]"));
  }

  @DisplayName("should not report an external link without line break")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "Texte [" + URL + " Titre] fin",
        "Texte [" + URL + "] fin",
        "Texte " + URL + "\nsuite",
        "Texte [" + URL + " Titre",
        "Texte [" + URL + " {{Modèle|a\nb}} Titre] fin",
        "Texte [" + URL + " [[Fichier:Exemple.png|vignette|a\nb]] Titre] fin"
      })
  void noLineBreak(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a bracketed external link after an opening bracket")
  @Test
  void bracketedLinkAfterOpeningBracket() {
    // WHEN
    final List<CheckError> errors = analyze("Texte [[" + URL + " Titre]\nsuite");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report an external link in a comment or a nowiki area")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "Texte <!-- [" + URL + " Titre\nsuite] --> fin",
        "Texte <nowiki>[" + URL + " Titre\nsuite]</nowiki> fin"
      })
  void ignoredAreas(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report each external link with a line break")
  @Test
  void severalLinks() {
    // GIVEN
    final String text = "[" + URL + " Titre\nsuite] et [" + OTHER_URL + "\nAutre]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(0, text.indexOf("[" + OTHER_URL));
  }

  private static void assertSingleError(
      final String text,
      final List<CheckError> errors,
      final String reported,
      final List<String> replacements) {
    final int begin = text.indexOf(reported);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + reported.length(),
                replacements.stream()
                    .<Suggestion>map(replacement -> new Replacement(replacement, false))
                    .toList()));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(text));
  }
}
