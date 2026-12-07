package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a079;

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
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.TextInput;

@CheckSpringBootTest
class CheckAlgorithm079Test {

  private static final int ALGORITHM = 79;
  private static final String URL = "https://example.com/page";
  private static final String QUESTION =
      "What description would you like to use for the external link?";
  private static final ExternalView VIEW = new ExternalView("External Viewer", URL);

  @Autowired private CheckAlgorithm079 algorithm;

  @DisplayName("should report a bracketed external link without description outside a reference")
  @ParameterizedTest
  @ValueSource(strings = {"[" + URL + "]", "[" + URL + " ]", "[" + URL + "   ]"})
  void bracketedLink(final String link) {
    // GIVEN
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
                List.of(
                    new TextInput("Add a description...", QUESTION, "[" + URL + " ", "]", "[]"),
                    new Replacement("<ref>" + URL + "</ref>", "Convert into <ref> tag", false),
                    new TextInput(
                        "Add a description and convert into <ref> tag",
                        QUESTION,
                        "<ref>[" + URL + " ",
                        "]</ref>",
                        "[]"),
                    VIEW)));
  }

  @DisplayName("should not report an external link with a description")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "Texte [" + URL + " Exemple] fin",
        "<ref>[" + URL + " Exemple]</ref>",
        "<ref>[" + URL + " [[Exemple]]]</ref>"
      })
  void linkWithDescription(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a free external link outside a reference")
  @Test
  void freeLinkOutsideReference() {
    // WHEN
    final List<CheckError> errors = analyze("Texte " + URL + " fin");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a free external link in a template inside a reference")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<ref>{{Lien web|url=" + URL + "|titre=Exemple}}</ref>",
        "<ref>{{Lien web|url=" + URL + "}}</ref>"
      })
  void freeLinkInTemplateInsideReference(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report a free external link in a reference inside a template")
  @Test
  void freeLinkInReferenceInsideTemplate() {
    // GIVEN
    final String text = "{{Infobox|site=<ref>" + URL + "</ref>}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(URL);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + URL.length(),
                List.of(
                    new TextInput("Add a description...", QUESTION, "[" + URL + " ", "]", "[]"),
                    VIEW)));
  }

  @DisplayName("should report a bracketed link alone in a reference and suggest removing brackets")
  @Test
  void bracketedLinkAloneInReference() {
    // GIVEN
    final String link = "[" + URL + "]";
    final String text = "Texte<ref>" + link + "  </ref>";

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
                List.of(
                    new TextInput("Add a description...", QUESTION, "[" + URL + " ", "]", "[]"),
                    new Replacement(URL, false),
                    VIEW)));
  }

  @DisplayName("should use the text after a bracketed link in a reference as its description")
  @Test
  void bracketedLinkFollowedByTextInReference() {
    // GIVEN
    final String reported = "[" + URL + "] Titre de la page ";
    final String text = "<ref>" + reported + "[[Lien]]</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(reported);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + reported.length(),
                List.of(
                    new TextInput(
                        "Add a description...",
                        QUESTION,
                        "[" + URL + " ",
                        "] Titre de la page ",
                        "[]"),
                    new Replacement("[" + URL + " Titre de la page]", false),
                    new Replacement(URL + " Titre de la page ", false),
                    VIEW)));
  }

  @DisplayName("should use the text after a free link in a reference as its description")
  @Test
  void freeLinkFollowedByTextInReference() {
    // GIVEN
    final String reported = URL + " Titre de la page";
    final String text = "<ref name=\"a\">" + reported + "</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(reported);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + reported.length(),
                List.of(
                    new TextInput(
                        "Add a description...",
                        QUESTION,
                        "[" + URL + " ",
                        "] Titre de la page",
                        "[]"),
                    new Replacement("[" + reported + "]", false),
                    VIEW)));
  }

  @DisplayName("should stop the description of a link in a reference at a square bracket")
  @Test
  void descriptionEndsAtClosingBracket() {
    // GIVEN
    final String reported = URL + " Titre";
    final String text = "<ref>" + reported + "] suite</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(reported);
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(Assertions.tuple(begin, begin + reported.length()));
  }

  @DisplayName("should report each external link without description once")
  @Test
  void severalLinks() {
    // GIVEN
    final String text = "[" + URL + "] et <ref>" + URL + "</ref> et [" + URL + " Exemple]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(0, text.indexOf("<ref>") + "<ref>".length());
  }

  @DisplayName("should not report an external link in a comment or a nowiki area")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "Texte <!-- [" + URL + "] --> fin",
        "Texte <nowiki>[" + URL + "]</nowiki> fin",
        "<ref><!-- " + URL + " --></ref>"
      })
  void ignoredAreas(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should offer manual suggestions only")
  @Test
  void noAutomaticReplacement() {
    // WHEN
    final List<CheckError> errors =
        analyze("[" + URL + "] <ref>[" + URL + "] Titre</ref> <ref>" + URL + " Titre</ref>");

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .isNotEmpty()
        .noneMatch(Replacement::automatic);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(text));
  }
}
