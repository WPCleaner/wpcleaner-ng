package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a088;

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
class CheckAlgorithm088Test {

  private static final int ALGORITHM = 88;
  private static final String TITLE = "Title";

  @Autowired private CheckAlgorithm088 algorithm;

  @DisplayName("should report a DEFAULTSORT starting with a space and remove the spaces")
  @Test
  void removeSpaces() {
    // GIVEN
    final String defaultSort = "{{DEFAULTSORT:  Doe, John }}";
    final String text = "Text\n" + defaultSort + "\n[[Catégorie:A]]";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                5,
                5 + defaultSort.length(),
                List.of(new Replacement("{{DEFAULTSORT:Doe, John}}", true))));
  }

  @DisplayName("should keep the alias, the comments and the other parameters")
  @Test
  void keepOtherParts() {
    // GIVEN
    final String text = "{{ CLEFDETRI <!-- a -->: Doe<!-- b -->|noerror}}";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{ CLEFDETRI <!-- a -->:Doe<!-- b -->|noerror}}", true)));
  }

  @DisplayName("should remove a DEFAULTSORT with only spaces")
  @Test
  void removeBlankDefaultSort() {
    // GIVEN
    final String text = "{{DEFAULTSORT:  }}{{DEFAULTSORT: |noerror}}";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 18, List.of(new Replacement("", true))),
            new CheckError(ALGORITHM, 18, text.length(), List.of(new Replacement("", true))));
  }

  @DisplayName("should not report a DEFAULTSORT without a leading space")
  @Test
  void ignoreDefaultSortWithoutSpace() {
    // GIVEN
    final String text =
        "{{DEFAULTSORT:Doe }}{{DEFAULTSORT:\nDoe}}{{DEFAULTSORT:}}{{DEFAULTSORT:<!-- a --> Doe}}";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a space before the name or other parser functions")
  @Test
  void ignoreOtherSpaces() {
    // GIVEN
    final String text = "{{ DEFAULTSORT:Doe}}{{lc: Doe}}{{Modèle| Doe}}";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a DEFAULTSORT in comments or nowiki")
  @Test
  void ignoreDefaultSortInIgnoredAreas() {
    // GIVEN
    final String text = "<!-- {{DEFAULTSORT: Doe}} --><nowiki>{{DEFAULTSORT: Doe}}</nowiki>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report in namespaces other than talk namespaces")
  @Test
  void handleNamespaces() {
    // GIVEN
    final String text = "{{DEFAULTSORT: Doe}}";

    // WHEN
    final List<CheckError> errorsInUser = analyze("Utilisateur:Title", text);
    final List<CheckError> errorsInUserTalk = analyze("Discussion utilisateur:Title", text);

    // THEN
    Assertions.assertThat(errorsInUser).hasSize(1);
    Assertions.assertThat(errorsInUserTalk).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
