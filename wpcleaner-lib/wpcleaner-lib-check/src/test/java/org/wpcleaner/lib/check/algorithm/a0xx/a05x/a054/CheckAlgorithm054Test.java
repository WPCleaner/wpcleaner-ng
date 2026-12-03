package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a054;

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
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm054Test {

  private static final int ALGORITHM = 54;
  private static final String TITLE = "Lyon";

  @Autowired private CheckAlgorithm054 algorithm;

  @DisplayName("should report breaks at the end of a bulleted item, offering their removal")
  @Test
  void reportBreaksAtEndOfItem() {
    // GIVEN
    final String text = "Texte\n* Premier <br />\n* Second <br> <BR/>  \nFin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf("<br>");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                text.indexOf("<br />"),
                text.indexOf("\n* Second"),
                List.of(new Replacement("", true))),
            new CheckError(
                ALGORITHM, secondBegin, text.indexOf("\nFin"), List.of(new Replacement("", true))));
  }

  @DisplayName("should report breaks at the end of nested bulleted items")
  @Test
  void reportNestedItems() {
    // GIVEN
    final String text = "* A\n** B<br>\n*# C<br>\n*: D<br>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).hasSize(3);
  }

  @DisplayName("should not report breaks outside bulleted items or before the end of the item")
  @Test
  void ignoreOtherBreaks() {
    // GIVEN
    final List<String> texts =
        List.of(
            "# Numéroté<br>",
            ": Indenté<br>",
            "; Terme<br>",
            "Texte<br>",
            "* Texte<br> suite",
            "* Texte<br></small>",
            "* Texte<br><!-- commentaire -->",
            "* Texte {{Modèle|<br>}}",
            "<nowiki>\n* Texte<br>\n</nowiki>",
            "* [[Paris|Texte]]",
            "[[Paris|Texte\n* suite<br>]]",
            "* Texte [[Catégorie:Paris|Clé<br>]]");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(errors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
  }

  @DisplayName(
      "should report breaks at the end of a link text, offering a manual fix closing the link")
  @Test
  void reportBreaksInsideLinks() {
    // GIVEN
    final String internalLink = "* [[Paris|Texte<br />]]";
    final String externalLink = "* [https://www.example.org Texte <br>] ";
    final String inlineCategory = "* [[:Catégorie:Paris|Texte<br>]]";
    final String interwikiLink = "* [[wikt:Paris|Texte<br>]]";

    // WHEN
    final List<CheckError> internalLinkErrors = analyze(internalLink);
    final List<CheckError> externalLinkErrors = analyze(externalLink);
    final List<CheckError> inlineCategoryErrors = analyze(inlineCategory);
    final List<CheckError> interwikiLinkErrors = analyze(interwikiLink);

    // THEN
    Assertions.assertThat(internalLinkErrors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                internalLink.indexOf("<br"),
                internalLink.length(),
                List.of(new Replacement("]]", false))));
    Assertions.assertThat(externalLinkErrors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                externalLink.indexOf("<br"),
                externalLink.length(),
                List.of(new Replacement("]", false))));
    Assertions.assertThat(inlineCategoryErrors)
        .extracting(CheckError::replacements)
        .containsExactly(List.of(new Replacement("]]", false)));
    Assertions.assertThat(interwikiLinkErrors)
        .extracting(CheckError::replacements)
        .containsExactly(List.of(new Replacement("]]", false)));
  }

  @DisplayName("should offer an automatic removal of breaks after a link")
  @Test
  void reportBreaksAfterLinks() {
    // GIVEN
    final String text = "* [[Paris|Texte]]<br>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                text.indexOf("<br>"),
                text.length(),
                List.of(new Replacement("", true))));
  }

  @DisplayName("should not report breaks only inside an image at the end of the item")
  @Test
  void ignoreBreaksInsideImages() {
    // GIVEN
    final String insideImage = "* [[Fichier:Lyon.jpg|vignette|Texte<br>]]";
    final String afterImage = "* [[Fichier:Lyon.jpg|vignette|Texte<br>]]<br>";

    // WHEN
    final List<CheckError> insideImageErrors = analyze(insideImage);
    final List<CheckError> afterImageErrors = analyze(afterImage);

    // THEN
    Assertions.assertThat(insideImageErrors).isEmpty();
    Assertions.assertThat(afterImageErrors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                afterImage.indexOf("<br>"),
                afterImage.length(),
                List.of(new Replacement("]]", false))));
  }

  @DisplayName("should offer a manual fix for breaks with attributes")
  @Test
  void reportBreaksWithAttributes() {
    // GIVEN
    final String text = "* Texte<br clear=\"all\"><br>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                text.indexOf("<br"),
                text.length(),
                List.of(new Replacement("", false))));
  }

  @DisplayName("should report a break after a template spanning several lines")
  @Test
  void reportBreaksAfterMultilineTemplate() {
    // GIVEN
    final String text = "* {{Modèle\n|texte}}<br>\nFin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("<br>"));
  }

  @DisplayName("should remove all the breaks in lists with the global fix")
  @Test
  void removeAllBreaks() {
    // GIVEN
    final String text = "* A<br>\n* [[B|b<br>]]\n* C<br clear=\"all\">\nD<br>";
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(TITLE, text);

    // WHEN
    final List<GlobalFix> fixes = algorithm.globalFixes();

    // THEN
    Assertions.assertThat(fixes)
        .extracting(GlobalFix::label)
        .containsExactly("Remove breaks in list");
    Assertions.assertThat(fixes.getFirst().fixedText().apply(analysis))
        .isEqualTo("* A\n* [[B|b]]\n* C\nD<br>");
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(TITLE, text));
  }
}
