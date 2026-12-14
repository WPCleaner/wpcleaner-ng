package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a510;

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
class CheckAlgorithm510Test {

  private static final int ALGORITHM = 510;
  private static final String ARTICLE = "Paris";

  @Autowired private CheckAlgorithm510 algorithm;

  @DisplayName("should expand the pipe trick in a reference, automatically in an article")
  @Test
  void expandInReference() {
    // GIVEN
    final String text = "a<ref>[[Paris (France)|]]</ref>";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[[Paris (France)|]]",
                new Replacement("[[Paris (France)|Paris]]", true),
                new Replacement("[[Paris (France)]]", false)));
  }

  @DisplayName("should expand the pipe trick in a gallery")
  @Test
  void expandInGallery() {
    // GIVEN
    final String text = "<gallery>\nFile:A.jpg|[[Lyon, Rhône|]]\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[[Lyon, Rhône|]]",
                new Replacement("[[Lyon, Rhône|Lyon]]", true),
                new Replacement("[[Lyon, Rhône]]", false)));
  }

  @DisplayName("should remove the namespace, the parenthesis and the comma, and trim")
  @Test
  void expandTextParts() {
    // GIVEN
    final String text =
        "<ref>[[Help:A (b)|]] [[:Category:C d|]] [[E, f (g)|]] [[H (i), j|]] [[Template:|]]</ref>";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().text())
        .containsExactly(
            "[[Help:A (b)|A]]",
            "[[:Category:C d|C d]]",
            "[[E, f (g)|E, f]]",
            "[[H (i), j|H (i)]]",
            "[[Template:]]");
  }

  @DisplayName("should expand the pipe trick of a link with an anchor")
  @Test
  void expandWithAnchor() {
    // GIVEN
    final String text = "<ref>[[Paris#Histoire|]]</ref>";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[Paris#Histoire|]]", new Replacement("[[Paris#Histoire]]", true)));
  }

  @DisplayName("should not make the expansion automatic outside the main namespace")
  @Test
  void expansionNotAutomaticOutsideMainNamespace() {
    // GIVEN
    final String text = "<ref>[[A (b)|]]</ref>";

    // WHEN
    final List<CheckError> errors = analyze("User:Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[[A (b)|]]",
                new Replacement("[[A (b)|A]]", false),
                new Replacement("[[A (b)]]", false)));
  }

  @DisplayName("should suggest the slash trick with the trailing slash, never automatically")
  @Test
  void slashTrick() {
    // GIVEN
    final String text = "a [[/Archive 1|]] b [[/|]] c";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[[/Archive 1|]]",
                new Replacement("[[/Archive 1/]]", false),
                new Replacement("[[/Archive 1]]", false)));
  }

  @DisplayName("should suggest the section name or no text for a link to a section")
  @Test
  void linkToSection() {
    // GIVEN
    final String text = "a [[Lyon#Histoire|]] b";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[[Lyon#Histoire|]]",
                new Replacement("[[Lyon#Histoire]]", false),
                new Replacement("[[Lyon#Histoire|Histoire]]", false)));
  }

  @DisplayName("should make the removal of the pipe automatic on a redirect to a section")
  @Test
  void linkToSectionInRedirect() {
    // GIVEN
    final String text = "#REDIRECT [[Lyon#Histoire|]]";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().automatic())
        .containsExactly(true);
  }

  @DisplayName("should not make the removal of the pipe automatic outside the main namespace")
  @Test
  void linkToSectionInRedirectOutsideMainNamespace() {
    // GIVEN
    final String text = "#REDIRECT [[Lyon#Histoire|]]";

    // WHEN
    final List<CheckError> errors = analyze("User:Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().automatic())
        .containsExactly(false);
  }

  @DisplayName("should not report other links")
  @Test
  void ignoreOtherLinks() {
    // GIVEN
    final String text =
        "[[A (b)|]] [[A|b]] [[A]] [[Lyon#|]] [[A, b|]] [[Lyon#Histoire|Texte]] [[File:A.jpg|thumb]]"
            + " <ref>[[A|b]] [[A]]</ref> <!-- <ref>[[A (b)|]]</ref> --> <nowiki>[[A#b|]]</nowiki>";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError error(
      final String text, final String found, final Replacement... replacements) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of(replacements));
  }
}
