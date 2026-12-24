package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a543;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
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
class CheckAlgorithm543Test {

  private static final int ALGORITHM = 543;

  @Autowired private CheckAlgorithm543 algorithm;

  @DisplayName("should replace automatically a pipe used between the URL and the text")
  @Test
  void replaceSeparatorPipe() {
    assertReplacements("[http://a.org| Title]", automatic("[http://a.org Title]"));
    assertReplacements("[http://a.org | Title]", automatic("[http://a.org Title]"));
    assertReplacements("[http://a.org |Title]", automatic("[http://a.org Title]"));
    assertReplacements("[http://a.org|| Title]", automatic("[http://a.org Title]"));
    assertReplacements("[http://a.org|''Title'']", automatic("[http://a.org ''Title'']"));
    assertReplacements("[http://a.org|\"Title\"]", automatic("[http://a.org \"Title\"]"));
    assertReplacements("[http://a.org|[[Title]]]", automatic("[http://a.org [[Title]]]"));
    assertReplacements("[http://a.org|]", automatic("[http://a.org]"));
    assertReplacements("[http://a.org |]", automatic("[http://a.org]"));
  }

  @DisplayName("should suggest a space then the encoding for a pipe followed by text")
  @Test
  void suggestForPipeFollowedByText() {
    assertReplacements(
        "[http://a.org/?id=1|Some title]",
        manual("[http://a.org/?id=1 Some title]"),
        manual("[http://a.org/?id=1%7CSome title]"));
    assertReplacements(
        "[http://a.org|Title]", manual("[http://a.org Title]"), manual("[http://a.org%7CTitle]"));
    assertReplacements(
        "[http://a.org|{{lang|en|Title}}]",
        manual("[http://a.org {{lang|en|Title}}]"),
        manual("[http://a.org%7C{{lang|en|Title}}]"));
  }

  @DisplayName("should keep the pipes of the link text")
  @Test
  void keepPipesOfText() {
    assertReplacements(
        "[http://a.org|Title | Site]",
        manual("[http://a.org Title | Site]"),
        manual("[http://a.org%7CTitle | Site]"));
  }

  @DisplayName("should not consider the beginning of a longer word as repeated")
  @Test
  void ignorePartiallyRepeatedWord() {
    assertReplacements(
        "[http://a.org|Par Paris]",
        manual("[http://a.org Par Paris]"),
        manual("[http://a.org%7CPar Paris]"));
  }

  @DisplayName("should suggest the encoding first for a pipe likely part of the URL")
  @Test
  void suggestEncodingFirst() {
    assertReplacements(
        "[http://a.org/?lr=en|fr&id=2 online]",
        manual("[http://a.org/?lr=en%7Cfr&id=2 online]"),
        manual("[http://a.org/?lr=en fr&id=2 online]"));
    assertReplacements(
        "[http://a.org/?q=a|b|c online]",
        manual("[http://a.org/?q=a%7Cb%7Cc online]"),
        manual("[http://a.org/?q=a b|c online]"));
  }

  @DisplayName("should suggest removing a word repeated after the pipe")
  @Test
  void suggestRemovingRepeatedWord() {
    assertReplacements(
        "[http://a.org|Paris Paris Match]",
        manual("[http://a.org Paris Match]"),
        manual("[http://a.org Paris Paris Match]"),
        manual("[http://a.org%7CParis Paris Match]"));
  }

  @DisplayName("should not replace automatically outside the main namespace")
  @Test
  void keepOtherNamespacesManual() {
    final String text = "[http://a.org| Title]";

    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", text));

    Assertions.assertThat(errors)
        .containsExactly(error(0, text.length(), manual("[http://a.org Title]")));
  }

  @DisplayName("should ignore other pipes")
  @Test
  void ignoreOtherPipes() {
    // GIVEN
    final String text =
        """
        [http://a.org Title | Site]
        [http://a.org/?id={{Wikidata|P1}} Title]
        [http://a.org/{{#if:x|y}} Title]
        [http://a.org/{{{id|}}} Title]
        [http://a.org{{!}}b Title]
        [http://a.org<!-- | --> Title]
        http://a.org|Title
        [not a link|Title]
        <nowiki>[http://a.org|Title]</nowiki>
        <!-- [http://a.org|Title] -->
        {{T|1=[http://a.org|Title]}}
        [[Page|[1]]]
        """;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report a link inside a reference")
  @Test
  void detectNestedLinks() {
    // GIVEN
    final String link = "[http://a.org| Title]";
    final String text = "<ref>{{T|x}} " + link + "</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf(link);
    Assertions.assertThat(errors)
        .containsExactly(error(begin, begin + link.length(), automatic("[http://a.org Title]")));
  }

  private void assertReplacements(final String text, final Replacement... replacements) {
    Assertions.assertThat(analyze(text))
        .as(text)
        .containsExactly(error(0, text.length(), replacements));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
  }

  private static CheckError error(
      final int begin, final int end, final Replacement... replacements) {
    return new CheckError(ALGORITHM, begin, end, Arrays.asList(replacements));
  }

  private static Replacement automatic(final String text) {
    return new Replacement(text, true);
  }

  private static Replacement manual(final String text) {
    return new Replacement(text, false);
  }
}
