package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a036;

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

@CheckSpringBootTest
class CheckAlgorithm036Test {

  private static final int ALGORITHM = 36;

  @Autowired private CheckAlgorithm036 algorithm;

  @DisplayName("should report a redirect with an equal sign before the link")
  @Test
  void reportEqualSign() {
    // GIVEN
    final String text = "#REDIRECT = [[Target]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 0, 9, List.of()));
  }

  @DisplayName("should report the longest alias, whatever its case")
  @Test
  void reportLongestAliasWhateverCase() {
    // GIVEN
    final String text = "#redirection=[[Target]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 0, 12, List.of()));
  }

  @DisplayName("should report redirects without a link after them")
  @Test
  void reportRedirectsWithoutLink() {
    // GIVEN
    final String text = "#REDIRECT [http://example.org Target]\n#REDIRECT Target\n#REDIRECT";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 9, List.of()),
            new CheckError(ALGORITHM, 38, 47, List.of()),
            new CheckError(ALGORITHM, 55, 64, List.of()));
  }

  @DisplayName("should accept valid redirects")
  @Test
  void acceptValidRedirects() {
    // GIVEN
    final List<String> texts =
        List.of(
            "#REDIRECT [[Target]]",
            "  #redirect:[[Target|Text]]\n[[Catégorie:Redirect]]",
            "#REDIRECTION[[Target]]",
            "#REDIRECT\n[[Target]]");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(errors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
  }

  @DisplayName("should accept redirect words followed by a link in the text")
  @Test
  void acceptRedirectWordsFollowedByLink() {
    // GIVEN
    final String text =
        "Text\n#REDIRECT [[Target]]\n#REDIRECT : [[Catégorie:Target]]\n#REDIRECT [[File:A.jpg]]"
            + "\n#REDIRECT [[en:Target]]\n#REDIRECT [[ex:Target]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore words starting with a redirect alias")
  @Test
  void ignoreLongerWords() {
    // GIVEN
    final String text = "#REDIRECTS = [[Target]]\n#REDIRECTIONS\n#REDIRECT_A";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore redirect aliases in URLs")
  @Test
  void ignoreUrls() {
    // GIVEN
    final String text =
        "[https://example.org/a/#redirect Text]"
            + " {{Lien web|url=https://example.org/b/#redirect |titre=B}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore redirect aliases in link anchors and link texts")
  @Test
  void ignoreInternalLinks() {
    // GIVEN
    final String text =
        "#REDIRECTION[[Enhydra|#REDIRECTION]]\n[[Liste des codes HTTP#Redirection|code 301]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report a redirect alias before an external link")
  @Test
  void reportAliasBeforeExternalLink() {
    // GIVEN
    final String text = "a<ref>#REDIRECTION [https://example.org/a Text]</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 6, 18, List.of()));
  }

  @DisplayName("should ignore redirects in comments and non-wiki tags")
  @Test
  void ignoreCommentsAndNonWikiTags() {
    // GIVEN
    final String text = "<!-- #REDIRECT = [[A]] --><nowiki>#REDIRECT = [[A]]</nowiki>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report nothing on a wiki without a redirect magic word")
  @Test
  void ignoreWikiWithoutRedirectMagicWord() {
    // GIVEN
    final String text = "#REDIRECT = [[Target]]";

    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis(
                PageAnalysisTestFactory.ENGLISH_WIKI, "Page", text));

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Page", text));
  }
}
