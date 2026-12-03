package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a057;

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
class CheckAlgorithm057Test {

  private static final int ALGORITHM = 57;

  @Autowired private CheckAlgorithm057 algorithm;

  @DisplayName("should not report headings without a colon at the end")
  @Test
  void ignoreHeadingsWithoutFinalColon() {
    Assertions.assertThat(analyze("== a:b ==\nc:\n=== d ===\n== :e ==\n== f <!-- g: --> ==\n== =="))
        .isEmpty();
  }

  @DisplayName("should fix automatically a heading ending with a colon")
  @Test
  void fixHeadingEndingWithColon() {
    Assertions.assertThat(analyze("a\n=== bcd : ===\ne"))
        .containsExactly(
            new CheckError(ALGORITHM, 2, 15, List.of(new Replacement("=== bcd ===", true))));
  }

  @DisplayName("should fix automatically a heading ending with a colon before a comment")
  @Test
  void fixHeadingWithComment() {
    Assertions.assertThat(analyze("== bcd: == <!-- e -->\nf"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 10, List.of(new Replacement("== bcd ==", true))));
  }

  @DisplayName("should remove all the colons at the end of a heading")
  @Test
  void fixHeadingEndingWithSeveralColons() {
    Assertions.assertThat(analyze("== bcd: : ==\ne"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 12, List.of(new Replacement("== bcd ==", true))));
  }

  @DisplayName("should fix manually a short heading ending with a colon")
  @Test
  void fixShortHeading() {
    Assertions.assertThat(analyze("== bc: ==\nd"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 9, List.of(new Replacement("== bc ==", false))));
    Assertions.assertThat(analyze("== : ==\nd"))
        .containsExactly(new CheckError(ALGORITHM, 0, 7, List.of(new Replacement("== ==", false))));
  }

  @DisplayName("should fix manually a heading ending with a colon inside a template")
  @Test
  void fixHeadingInTemplate() {
    Assertions.assertThat(analyze("{{a|\n== bcd: ==\n}}"))
        .containsExactly(
            new CheckError(ALGORITHM, 5, 15, List.of(new Replacement("== bcd ==", false))));
  }

  @DisplayName("should fix manually a heading ending with a colon and unbalanced equal signs")
  @Test
  void fixIncoherentHeading() {
    Assertions.assertThat(analyze("=== bcd: ==\ne"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 11, List.of(new Replacement("== = bcd ==", false))));
  }

  @DisplayName("should report headings ending with a colon in even namespaces only")
  @Test
  void checkNamespaces() {
    Assertions.assertThat(analyze("Modèle:Paris", "== bcd: ==")).hasSize(1);
    Assertions.assertThat(analyze("Discussion utilisateur:Paris", "== bcd: ==")).isEmpty();
  }

  @DisplayName("should fix all headings ending with a colon with a global fix")
  @Test
  void fixAllHeadings() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis("Paris", "== abc: ==\nd:\n=== ef: ===\n== g ==");

    // WHEN
    final List<String> fixedTexts =
        algorithm.globalFixes().stream().map(fix -> fix.fixedText().apply(analysis)).toList();

    // THEN
    Assertions.assertThat(algorithm.globalFixes())
        .extracting(GlobalFix::label)
        .containsExactly("Fix all titles");
    Assertions.assertThat(fixedTexts).containsExactly("== abc ==\nd:\n=== ef ===\n== g ==");
  }

  private List<CheckError> analyze(final String text) {
    return analyze("Paris", text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
