package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a044;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm044Test {

  private static final int ALGORITHM = 44;

  @Autowired private CheckAlgorithm044 algorithm;

  @DisplayName("should not report headings without bold")
  @Test
  void ignoreHeadingsWithoutBold() {
    Assertions.assertThat(analyze("== a ==\nb '''c''' d\n=== ''e'' ===\n== f'g ==")).isEmpty();
  }

  @DisplayName("should not report bold in a reference or a comment of a heading")
  @Test
  void ignoreBoldInReferenceOrComment() {
    Assertions.assertThat(analyze("== a<ref>'''b'''</ref> ==\n== c<!-- '''d''' --> ==\ne"))
        .isEmpty();
  }

  @DisplayName("should not report an apostrophe between italics in a heading")
  @Test
  void ignoreApostropheInItalic() {
    Assertions.assertThat(analyze("== ''l''' ''a'' ==\nb")).isEmpty();
  }

  @DisplayName("should fix automatically a heading entirely in bold")
  @Test
  void fixHeadingInBold() {
    Assertions.assertThat(analyze("a\n== '''b c''' ==\nd"))
        .containsExactly(
            new CheckError(ALGORITHM, 2, 17, List.of(new Replacement("== b c ==", true))));
  }

  @DisplayName("should fix automatically a heading in bold followed by a reference")
  @Test
  void fixHeadingInBoldWithReference() {
    Assertions.assertThat(analyze("=== '''b''' <ref>c</ref> <ref>d</ref> ===\ne"))
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                41,
                List.of(new Replacement("=== b <ref>c</ref> <ref>d</ref> ===", true))));
  }

  @DisplayName("should keep italic when removing bold from a heading")
  @Test
  void fixHeadingInBoldItalic() {
    Assertions.assertThat(analyze("== '''''b''''' ==\nc"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 17, List.of(new Replacement("== ''b'' ==", true))));
  }

  @DisplayName("should fix manually a heading partially in bold")
  @Test
  void fixHeadingPartiallyInBold() {
    Assertions.assertThat(analyze("== a '''b''' ==\nc"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 15, List.of(new Replacement("== a b ==", false))));
  }

  @DisplayName("should fix manually a heading starting in bold")
  @Test
  void fixHeadingStartingInBold() {
    Assertions.assertThat(analyze("== '''a''' b ==\nc"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 15, List.of(new Replacement("== a b ==", false))));
  }

  @DisplayName("should fix manually a heading with several bold parts")
  @Test
  void fixHeadingWithSeveralBolds() {
    Assertions.assertThat(analyze("== '''a''' '''b''' ==\nc"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 21, List.of(new Replacement("== a b ==", false))));
  }

  @DisplayName("should fix manually a heading in bold inside a template")
  @Test
  void fixHeadingInTemplate() {
    Assertions.assertThat(analyze("{{a|\n== '''b''' ==\n}}"))
        .containsExactly(
            new CheckError(ALGORITHM, 5, 18, List.of(new Replacement("== b ==", false))));
  }

  @DisplayName("should fix manually a heading with unbalanced equal signs")
  @Test
  void fixIncoherentHeading() {
    Assertions.assertThat(analyze("== '''b''' ===\nc"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 14, List.of(new Replacement("== b ===", false))));
  }

  @DisplayName("should report without replacement a heading with an unclosed bold")
  @Test
  void reportUnclosedBold() {
    Assertions.assertThat(analyze("== '''b ==\nc"))
        .containsExactly(new CheckError(ALGORITHM, 0, 10, List.of()));
    Assertions.assertThat(analyze("== '''a''' '''b ==\nc"))
        .containsExactly(new CheckError(ALGORITHM, 0, 18, List.of()));
  }

  @DisplayName("should report bold headings in even namespaces only")
  @Test
  void checkNamespaces() {
    Assertions.assertThat(analyze("Modèle:Paris", "== '''a''' ==")).hasSize(1);
    Assertions.assertThat(analyze("Discussion utilisateur:Paris", "== '''a''' ==")).isEmpty();
  }

  @DisplayName("should fix all bold headings with a global fix")
  @Test
  void fixAllBoldHeadings() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            "Paris", "== '''a''' ==\nb '''c'''\n=== d '''e''' ===\n== '''f ==");

    // WHEN
    final List<String> fixedTexts =
        algorithm.globalFixes().stream().map(fix -> fix.fixedText().apply(analysis)).toList();

    // THEN
    Assertions.assertThat(algorithm.globalFixes())
        .extracting(GlobalFix::label)
        .containsExactly("Fix all bold headlines");
    Assertions.assertThat(fixedTexts)
        .containsExactly("== a ==\nb '''c'''\n=== d e ===\n== '''f ==");
  }

  private List<CheckError> analyze(final String text) {
    return analyze("Paris", text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
