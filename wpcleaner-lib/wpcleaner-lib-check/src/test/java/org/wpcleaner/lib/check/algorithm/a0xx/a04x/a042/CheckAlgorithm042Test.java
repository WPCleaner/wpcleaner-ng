package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a042;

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
class CheckAlgorithm042Test {

  private static final int ALGORITHM = 42;

  @Autowired private CheckAlgorithm042 algorithm;

  @DisplayName("should suggest del and s tags for each tag of a complete pair, keeping attributes")
  @Test
  void replaceCompleteTag() {
    // GIVEN
    final String text = "a <STRIKE class=\"x\">b</Strike > c";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "<STRIKE class=\"x\">",
                List.of(
                    new Replacement("<del class=\"x\">", false),
                    new Replacement("<s class=\"x\">", false))),
            error(
                text,
                "</Strike >",
                List.of(new Replacement("</del >", false), new Replacement("</s >", false))));
  }

  @DisplayName("should suggest del and s tags for unclosed and unopened tags")
  @Test
  void replaceIncompleteTags() {
    // GIVEN
    final String text = "a </strike> b <strike> c";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "</strike>",
                List.of(new Replacement("</del>", false), new Replacement("</s>", false))),
            error(
                text,
                "<strike>",
                List.of(new Replacement("<del>", false), new Replacement("<s>", false))));
  }

  @DisplayName("should suggest deleting a self closed tag")
  @Test
  void deleteSelfClosedTag() {
    // GIVEN
    final String text = "a <strike /> b";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "<strike />", List.of(new Replacement("", false))));
  }

  @DisplayName("should report tags in subject namespaces, but not in talk pages")
  @Test
  void ignoreNamespaces() {
    // GIVEN
    final String text = "<strike>a</strike>";

    // WHEN
    final List<CheckError> userErrors = analyze("Utilisateur:Paris", text);
    final List<CheckError> talkErrors = analyze("Discussion utilisateur:Paris", text);

    // THEN
    Assertions.assertThat(userErrors).hasSize(2);
    Assertions.assertThat(talkErrors).isEmpty();
  }

  @DisplayName("should not report other tags, or tags in comments and non wiki content")
  @Test
  void ignoreOtherTags() {
    // GIVEN
    final String text =
        "<s>a</s> <del>a</del> <strong>a</strong> <!-- <strike>a</strike> --> <nowiki><strike>a</strike></nowiki> <pre><strike>a</strike></pre> <syntaxhighlight lang=\"x\"><strike>a</strike></syntaxhighlight>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError error(
      final String text, final String found, final List<Replacement> replacements) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), replacements);
  }
}
