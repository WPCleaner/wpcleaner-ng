package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a053;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm053Test {

  private static final int ALGORITHM = 53;
  private static final String EN = "[[en:Lyon]]";
  private static final String DE = "[[de:Lyon|Stadt]]";
  private static final String CATEGORY = "[[Catégorie:Lyon]]";

  @Autowired private CheckAlgorithm053 algorithm;

  @DisplayName(
      "should report language links before the last category, offering a manual inline link")
  @Test
  void reportLanguageLinksBeforeLastCategory() {
    // GIVEN
    final String text =
        EN + "\nTexte " + DE + "\n[[Catégorie:Ville]]\n" + CATEGORY + "\n[[es:Lyon]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    final int deBegin = text.indexOf(DE);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, EN.length(), List.of(new Replacement("[[:en:Lyon]]", false))),
            new CheckError(
                ALGORITHM,
                deBegin,
                deBegin + DE.length(),
                List.of(new Replacement("[[:de:Lyon|Stadt]]", false))));
  }

  @DisplayName("should report a language link between categories")
  @Test
  void reportLanguageLinkBetweenCategories() {
    // GIVEN
    final String text = "[[Catégorie:Ville]]\n" + EN + "\n" + CATEGORY;

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(text.indexOf(EN));
  }

  @DisplayName("should not report pages without categories nor links after the last category")
  @Test
  void ignoreLinksAfterLastCategory() {
    // GIVEN
    final String withoutCategory = "Texte " + EN + "\n" + DE;
    final String afterCategory = "Texte\n" + CATEGORY + EN + "\n" + DE;
    final String inlineLinks = "[[:en:Lyon]] [[Paris]]\n" + CATEGORY;
    final String inlineCategory = EN + "\n[[:Catégorie:Lyon]]";

    // WHEN
    final List<CheckError> errorsWithoutCategory = analyze("Lyon", withoutCategory);
    final List<CheckError> errorsAfterCategory = analyze("Lyon", afterCategory);
    final List<CheckError> errorsInlineLinks = analyze("Lyon", inlineLinks);
    final List<CheckError> errorsInlineCategory = analyze("Lyon", inlineCategory);

    // THEN
    Assertions.assertThat(errorsWithoutCategory).isEmpty();
    Assertions.assertThat(errorsAfterCategory).isEmpty();
    Assertions.assertThat(errorsInlineLinks).isEmpty();
    Assertions.assertThat(errorsInlineCategory).isEmpty();
  }

  @DisplayName("should report in talk pages too")
  @Test
  void reportInTalkPages() {
    // GIVEN
    final String text = EN + "\n" + CATEGORY;

    // WHEN
    final List<CheckError> errors = analyze("Discussion utilisateur:Lyon", text);

    // THEN
    Assertions.assertThat(errors).hasSize(1);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
