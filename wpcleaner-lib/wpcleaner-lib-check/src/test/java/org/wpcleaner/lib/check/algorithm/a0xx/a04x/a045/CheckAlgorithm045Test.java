package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a045;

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
class CheckAlgorithm045Test {

  private static final int ALGORITHM = 45;
  private static final String EN = "[[en:Lyon]]";

  @Autowired private CheckAlgorithm045 algorithm;

  @DisplayName("should automatically delete the second occurrence of a language link")
  @Test
  void deleteDuplicateLanguageLink() {
    // GIVEN
    final String text = "Texte.\n" + EN + "\n[[de:Lyon]]\n  [[en:Lyon_|Autre]] \nFin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, text.indexOf("\n  [[en") + 1, text.indexOf("Fin"), deletion(true)));
  }

  @DisplayName("should delete only the link when other text is on the same line")
  @Test
  void deleteOnlyLinkInsideLine() {
    // GIVEN
    final String text = EN + "\nTexte " + EN + " suite.";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.lastIndexOf(EN);
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, begin, begin + EN.length(), deletion(true)));
  }

  @DisplayName("should report a duplicate language link whatever the case of its prefix")
  @Test
  void deleteDuplicateLanguageLinkWithPrefixInUpperCase() {
    // GIVEN
    final String duplicate = "[[EN:Lyon]]";
    final String text = EN + "\nTexte " + duplicate + " suite.";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(duplicate);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, begin, begin + duplicate.length(), deletion(true)));
  }

  @DisplayName("should not report links present only once for each language and target")
  @Test
  void ignoreSingleLanguageLinks() {
    // GIVEN
    final String text = EN + " [[en:Paris]] [[de:Lyon]] [[:en:Lyon]] [[Lyon]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName(
      "should keep the first link after the last title or category, otherwise the last one")
  @Test
  void keepLinkAfterLastTitleOrCategory() {
    // GIVEN
    final String afterTitle = EN + "\n== Titre ==\n" + EN + "\n" + EN;
    final String afterCategory = EN + "\n[[Catégorie:Lyon]]\n" + EN + "\n" + EN;
    final String beforeTitle = EN + "\n" + EN + "\n== Titre ==";

    // WHEN
    final List<CheckError> errorsAfterTitle = analyze(afterTitle);
    final List<CheckError> errorsAfterCategory = analyze(afterCategory);
    final List<CheckError> errorsBeforeTitle = analyze(beforeTitle);

    // THEN
    Assertions.assertThat(errorsAfterTitle)
        .extracting(CheckError::begin)
        .containsExactly(0, afterTitle.lastIndexOf(EN));
    Assertions.assertThat(errorsAfterCategory)
        .extracting(CheckError::begin)
        .containsExactly(0, afterCategory.lastIndexOf(EN));
    Assertions.assertThat(errorsBeforeTitle).extracting(CheckError::begin).containsExactly(0);
  }

  @DisplayName("should fix manually when a link is inside a template or a function")
  @Test
  void fixManuallyInsideTemplatesAndFunctions() {
    // GIVEN
    final String text =
        "{{Modèle|"
            + EN
            + "}}\n{{#if:x|[[de:Lyon]]}}\n== Titre ==\n[[es:A]]\n{{#if:x|[[fr:A]]}}\n[[de:Lyon]]\n"
            + EN
            + "\n[[fr:A]]\n[[es:A]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(deletion(false), deletion(false), deletion(false), deletion(true));
  }

  @DisplayName("should report only in articles")
  @Test
  void ignoreOtherNamespaces() {
    // GIVEN
    final String text = EN + "\n" + EN;

    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Modèle:Lyon", text));

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should delete all the duplicate links with the global fix")
  @Test
  void deleteAll() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            "Lyon", EN + "\n[[de:Lyon]]\nTexte " + EN + " [[de:Lyon]]\n" + EN + "\nFin");

    // WHEN
    final String fixed = algorithm.globalFixes().getFirst().fixedText().apply(analysis);

    // THEN
    Assertions.assertThat(fixed).isEqualTo(EN + "\n[[de:Lyon]]\nTexte  \nFin");
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
  }

  private static List<Replacement> deletion(final boolean automatic) {
    return List.of(new Replacement("", automatic));
  }
}
