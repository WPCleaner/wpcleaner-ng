package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a051;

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
class CheckAlgorithm051Test {

  private static final int ALGORITHM = 51;
  private static final String EN = "[[en:Lyon]]";
  private static final String DE = "[[de:Lyon|Stadt]]";

  @Autowired private CheckAlgorithm051 algorithm;

  @DisplayName("should report language links before the last title, offering a manual inline link")
  @Test
  void reportLanguageLinksBeforeLastTitle() {
    // GIVEN
    final String text = EN + "\n== A ==\nTexte " + DE + ".\n== B ==\n[[es:Lyon]]";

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

  @DisplayName("should report a language link inside the last title")
  @Test
  void reportLanguageLinkInsideLastTitle() {
    // GIVEN
    final String text = "== A " + EN + " ==\nTexte";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(text.indexOf(EN));
  }

  @DisplayName("should not report pages without titles nor links after the last title")
  @Test
  void ignoreLinksAfterLastTitle() {
    // GIVEN
    final String withoutTitle = "Texte " + EN + "\n" + DE;
    final String afterTitle = "== A ==\nTexte\n" + EN + "\n" + DE;
    final String inlineLinks = "[[:en:Lyon]] [[Paris]]\n== A ==";

    // WHEN
    final List<CheckError> errorsWithoutTitle = analyze("Lyon", withoutTitle);
    final List<CheckError> errorsAfterTitle = analyze("Lyon", afterTitle);
    final List<CheckError> errorsInlineLinks = analyze("Lyon", inlineLinks);

    // THEN
    Assertions.assertThat(errorsWithoutTitle).isEmpty();
    Assertions.assertThat(errorsAfterTitle).isEmpty();
    Assertions.assertThat(errorsInlineLinks).isEmpty();
  }

  @DisplayName("should report in even namespaces only")
  @Test
  void reportInEvenNamespacesOnly() {
    // GIVEN
    final String text = EN + "\n== A ==";

    // WHEN
    final List<CheckError> errorsInUser = analyze("Utilisateur:Lyon", text);
    final List<CheckError> errorsInTalk = analyze("Discussion utilisateur:Lyon", text);

    // THEN
    Assertions.assertThat(errorsInUser).hasSize(1);
    Assertions.assertThat(errorsInTalk).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
