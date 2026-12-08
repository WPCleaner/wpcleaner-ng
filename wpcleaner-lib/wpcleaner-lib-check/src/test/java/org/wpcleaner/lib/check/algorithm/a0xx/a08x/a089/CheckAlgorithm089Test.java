package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a089;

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
class CheckAlgorithm089Test {

  private static final int ALGORITHM = 89;
  private static final String TITLE = "John Doe";

  @Autowired private CheckAlgorithm089 algorithm;

  @DisplayName("should report a DEFAULTSORT without a space after the comma and add it")
  @Test
  void addSpace() {
    // GIVEN
    final String defaultSort = "{{DEFAULTSORT:Doe,John}}";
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

  @DisplayName("should remove the spaces before the comma and keep the other parts")
  @Test
  void keepOtherParts() {
    // GIVEN
    final String text = "{{ CLEFDETRI <!-- a -->: Doe  ,John <!-- b -->|noerror}}";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement("{{ CLEFDETRI <!-- a -->: Doe, John <!-- b -->|noerror}}", false)));
  }

  @DisplayName("should fix automatically when the title matches the names")
  @Test
  void fixAutomaticallyWhenTitleMatches() {
    // GIVEN
    final String text = "{{DEFAULTSORT:Doe,John}}";

    // WHEN
    final List<Boolean> automatic =
        List.of(
            isAutomatic("john doe", text),
            isAutomatic("John-Doe", text),
            isAutomatic("Jöhn Doe", text),
            isAutomatic("John Doe (actor)", text),
            isAutomatic("john doe (actor)", text),
            isAutomatic("JohnDoe", text),
            isAutomatic("John Doe Jr", text),
            isAutomatic("(John) Doe", text));

    // THEN
    Assertions.assertThat(automatic)
        .containsExactly(true, true, true, true, true, true, false, false);
  }

  @DisplayName("should fix automatically with special characters or parentheses")
  @Test
  void fixAutomaticallyWithSpecialCharactersAndParentheses() {
    // GIVEN
    final String text = "{{DEFAULTSORT:Dupont-Durand,Jean}}";

    // WHEN
    final boolean automatic = isAutomatic("Jean Dupont Durand", text);
    final boolean automaticWithAccents = isAutomatic("Jean Dupônt-Durand", text);
    final boolean automaticWithAccentsInSortKey =
        isAutomatic("Jean Dupont-Durand", "{{DEFAULTSORT:Dupônt-Durand,Jean}}");
    final boolean automaticWithParentheses =
        isAutomatic("jean (fils) dupont", "{{DEFAULTSORT:Dupont,Jean (fils)}}");

    // THEN
    Assertions.assertThat(automatic).isTrue();
    Assertions.assertThat(automaticWithAccents).isTrue();
    Assertions.assertThat(automaticWithAccentsInSortKey).isTrue();
    Assertions.assertThat(automaticWithParentheses).isTrue();
  }

  @DisplayName("should not report a DEFAULTSORT with a comma not followed by a letter")
  @Test
  void ignoreCommaNotFollowedByLetter() {
    // GIVEN
    final String text =
        "{{DEFAULTSORT:Doe, John}}{{DEFAULTSORT:Doe,1}}{{DEFAULTSORT:Doe,}}{{DEFAULTSORT:Doe}}"
            + "{{DEFAULTSORT: ,John}}{{DEFAULTSORT:Doe, John,Jr}}{{DEFAULTSORT:Doe,<!-- a -->John}}";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore commas inside comments, templates, functions and parameters")
  @Test
  void ignoreNestedCommas() {
    // GIVEN
    final String ignored =
        "{{DEFAULTSORT:Doe<!-- a,b -->}}{{DEFAULTSORT:{{X|a,b,c}}}}"
            + "{{DEFAULTSORT:{{lc:A,B}}}}{{DEFAULTSORT:{{{a,b}}}}}";
    final String reported = "{{DEFAULTSORT:{{X|a,b}},John}}";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, ignored + reported);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                ignored.length(),
                ignored.length() + reported.length(),
                List.of(new Replacement("{{DEFAULTSORT:{{X|a,b}}, John}}", false))));
  }

  @DisplayName("should not report a DEFAULTSORT in comments or nowiki, or other functions")
  @Test
  void ignoreDefaultSortInIgnoredAreas() {
    // GIVEN
    final String text =
        "<!-- {{DEFAULTSORT:Doe,John}} --><nowiki>{{DEFAULTSORT:Doe,John}}</nowiki>"
            + "{{lc:Doe,John}}{{Modèle|Doe,John}}";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report in every namespace, fixing automatically only in the main namespace")
  @Test
  void handleNamespaces() {
    // GIVEN
    final String text = "{{DEFAULTSORT:Doe,John}}";

    // WHEN
    final List<CheckError> errorsInUser = analyze("Utilisateur:John Doe", text);
    final List<CheckError> errorsInTalk = analyze("Discussion:John Doe", text);

    // THEN
    Assertions.assertThat(errorsInUser)
        .extracting(CheckError::replacements)
        .containsExactly(List.of(new Replacement("{{DEFAULTSORT:Doe, John}}", false)));
    Assertions.assertThat(errorsInTalk)
        .extracting(CheckError::replacements)
        .containsExactly(List.of(new Replacement("{{DEFAULTSORT:Doe, John}}", false)));
  }

  private boolean isAutomatic(final String title, final String text) {
    return analyze(title, text).stream()
        .flatMap(error -> error.replacements().stream())
        .map(Replacement.class::cast)
        .anyMatch(Replacement::automatic);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
