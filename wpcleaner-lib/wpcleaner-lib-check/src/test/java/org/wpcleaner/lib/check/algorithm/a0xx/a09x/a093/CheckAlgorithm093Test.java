package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a093;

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
class CheckAlgorithm093Test {

  private static final int ALGORITHM = 93;

  @Autowired private CheckAlgorithm093 algorithm;

  @DisplayName("should report a bracketed link with a doubled prefix, fixing it automatically")
  @Test
  void reportDoubledPrefixInBracketedLink() {
    // GIVEN
    final String text = "a [http://http://example.com  b ''c''] d";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[http://http://example.com  b ''c'']",
                new Replacement("[http://example.com  b ''c'']", true)));
  }

  @DisplayName("should report a free link with a doubled prefix, whatever the case")
  @Test
  void reportDoubledPrefixInFreeLink() {
    // GIVEN
    final String text = "a HTTP://Http://example.com b";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "HTTP://Http://example.com", new Replacement("http://example.com", true)));
  }

  @DisplayName("should report an incomplete second prefix, keeping the complete first one")
  @Test
  void reportIncompleteSecondPrefix() {
    // GIVEN
    final String text = "[http://http:/example.com b] [https://http:example.com c]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[http://http:/example.com b]",
                new Replacement("[http://example.com b]", false)),
            error(
                text,
                "[https://http:example.com c]",
                new Replacement("[https://example.com c]", false)));
  }

  @DisplayName("should suggest both complete prefixes, automatic when https replaces http")
  @Test
  void reportDifferentCompletePrefixes() {
    // GIVEN
    final String text = "[http://https://example.com b] [https://http://example.com c]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[http://https://example.com b]",
                new Replacement("[https://example.com b]", true),
                new Replacement("[http://example.com b]", false)),
            error(
                text,
                "[https://http://example.com c]",
                new Replacement("[http://example.com c]", false),
                new Replacement("[https://example.com c]", true)));
  }

  @DisplayName("should report an incomplete prefix written before a free link")
  @Test
  void reportPrefixBeforeFreeLink() {
    // GIVEN
    final String text = "a https:http://example.com b http:/https://example.org c";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "https:http://example.com", new Replacement("http://example.com", false)),
            error(
                text, "http:/https://example.org", new Replacement("https://example.org", false)));
  }

  @DisplayName("should report a prefix before a free link inside square brackets")
  @Test
  void reportPrefixBeforeFreeLinkInBrackets() {
    // GIVEN
    final String text = "a [http:http://example.com b] c";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "http:http://example.com", new Replacement("http://example.com", false)));
  }

  @DisplayName("should report doubled prefixes with nothing after them, keeping a complete prefix")
  @Test
  void reportNothingAfterPrefixes() {
    // GIVEN
    final String text = "[http://http:// a] [http://http: b]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[http://http:// a]", new Replacement("[http:// a]", true)),
            error(text, "[http://http: b]", new Replacement("[http:// b]", false)));
  }

  @DisplayName("should report prefixes separated by a comment, removing it without automatic fix")
  @Test
  void reportPrefixesSeparatedByComment() {
    // GIVEN
    final String text =
        "[http://<!-- a -->http://example.com b] [http://http://<!-- c -->example.org d]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[http://<!-- a -->http://example.com b]",
                new Replacement("[http://example.com b]", false)),
            error(
                text,
                "[http://http://<!-- c -->example.org d]",
                new Replacement("[http://<!-- c -->example.org d]", true)));
  }

  @DisplayName("should not report links with a single prefix")
  @Test
  void ignoreSinglePrefix() {
    // GIVEN
    final String text =
        "[http://example.com/http://a b] https://example.org"
            + " <!-- http://http://a --> <nowiki>http://http://b</nowiki>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a prefix before a bracketed link")
  @Test
  void ignorePrefixBeforeBracketedLink() {
    // GIVEN
    final String text = "http:[http://example.com b]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report links in talk namespaces, without automatic fix")
  @Test
  void reportInTalkNamespace() {
    // GIVEN
    final String text = "[http://http://example.com b]";

    // WHEN
    final List<CheckError> templateErrors = analyze("Modèle:Paris", text);
    final List<CheckError> talkErrors = analyze("Discussion utilisateur:Paris", text);

    // THEN
    Assertions.assertThat(templateErrors)
        .containsExactly(error(text, text, new Replacement("[http://example.com b]", true)));
    Assertions.assertThat(talkErrors)
        .containsExactly(error(text, text, new Replacement("[http://example.com b]", false)));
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
