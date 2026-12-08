package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a083;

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
import org.wpcleaner.lib.check.TableOfContentsEdit;

@CheckSpringBootTest
class CheckAlgorithm083Test {

  private static final int ALGORITHM = 83;

  @Autowired private CheckAlgorithm083 algorithm;

  @DisplayName("should not report a page without titles")
  @Test
  void ignoreNoTitle() {
    Assertions.assertThat(analyze("a")).isEmpty();
  }

  @DisplayName("should not report a first title of level 2")
  @Test
  void ignoreFirstTitleLevel2() {
    Assertions.assertThat(analyze("== a ==\n=== b ===\n== c ==")).isEmpty();
  }

  @DisplayName("should not report a first title of level 1 followed by a title of level 2")
  @Test
  void ignoreFirstTitleLevel1() {
    Assertions.assertThat(analyze("= a =\n== b ==")).isEmpty();
  }

  @DisplayName("should not report titles of a level deeper or equal to the first title")
  @Test
  void ignoreDeeperTitles() {
    Assertions.assertThat(analyze("=== a ===\n==== b ====\n=== c ===")).isEmpty();
  }

  @DisplayName("should fix automatically the first title followed by a title of a lower level")
  @Test
  void fixFirstTitle() {
    final List<CheckError> errors = analyze("=== a ===\nb\n== c ==");

    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                9,
                List.of(new Replacement("== a ==", true), new TableOfContentsEdit())));
  }

  @DisplayName("should fix the first title to the level of the next title")
  @Test
  void fixFirstTitleToLevelOfNextTitle() {
    final List<CheckError> errors = analyze("===== a =====\n=== b ===\n== c ==");

    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                13,
                List.of(new Replacement("=== a ===", true), new TableOfContentsEdit())));
  }

  @DisplayName("should report only the first title of a lower level after other titles")
  @Test
  void reportLowerTitle() {
    final List<CheckError> errors = analyze("=== a ===\n==== b ====\n=== c ===\n== d ==\n= e =");

    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 32, 39, List.of(new TableOfContentsEdit())));
  }

  @DisplayName("should keep the text after the first title outside the fix")
  @Test
  void fixFirstTitleWithComment() {
    final List<CheckError> errors = analyze("=== a === <!-- b -->\n== c ==");

    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                9,
                List.of(new Replacement("== a ==", true), new TableOfContentsEdit())));
  }

  @DisplayName("should not fix automatically an incoherent first title")
  @Test
  void fixManuallyIncoherentFirstTitle() {
    final List<CheckError> errors = analyze("=== a ====\n== b ==");

    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                10,
                List.of(new Replacement("== a = ==", false), new TableOfContentsEdit())));
  }

  @DisplayName("should not fix automatically when the next title is incoherent")
  @Test
  void fixManuallyIncoherentNextTitle() {
    final List<CheckError> errors = analyze("=== a ===\n== b ===");

    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                9,
                List.of(new Replacement("== a ==", false), new TableOfContentsEdit())));
  }

  @DisplayName("should not fix automatically a first title inside a template")
  @Test
  void fixManuallyTitleInsideTemplate() {
    final List<CheckError> errors = analyze("{{b|x=\n=== a ===\n}}\n== c ==");

    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                7,
                16,
                List.of(new Replacement("== a ==", false), new TableOfContentsEdit())));
  }

  @DisplayName("should not fix automatically a first title in a page with an include area")
  @Test
  void fixManuallyWithIncludeArea() {
    final List<CheckError> errors = analyze("=== a ===\n== b ==\n<noinclude>c</noinclude>");

    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                9,
                List.of(new Replacement("== a ==", false), new TableOfContentsEdit())));
  }

  @DisplayName("should fix automatically in the file namespace")
  @Test
  void fixFileNamespace() {
    Assertions.assertThat(analyze("Fichier:Paris.jpg", "=== a ===\n== b =="))
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                9,
                List.of(new Replacement("== a ==", true), new TableOfContentsEdit())));
  }

  @DisplayName("should fix manually in other namespaces")
  @Test
  void fixManuallyOtherNamespaces() {
    final CheckError expected =
        new CheckError(
            ALGORITHM, 0, 9, List.of(new Replacement("== a ==", false), new TableOfContentsEdit()));

    Assertions.assertThat(analyze("Utilisateur:Paris", "=== a ===\n== b =="))
        .containsExactly(expected);
    Assertions.assertThat(analyze("Discussion utilisateur:Paris", "=== a ===\n== b =="))
        .containsExactly(expected);
  }

  @DisplayName("should decrease the level of titles before the first title of a lower level")
  @Test
  void decreaseLevelsWithGlobalFix() {
    final String text =
        "x\n==== a ====\n===== b =====\n==== c ====\n== d ==\n=== e ===\n= f =\n==== g ====";

    final List<String> fixedTexts = applyGlobalFixes(text);

    Assertions.assertThat(algorithm.globalFixes())
        .extracting(GlobalFix::label)
        .containsExactly("Decrease the level of titles before the first title of a lower level");
    Assertions.assertThat(fixedTexts)
        .containsExactly("x\n== a ==\n=== b ===\n== c ==\n== d ==\n=== e ===\n= f =\n==== g ====");
  }

  @DisplayName("should not change titles with the global fix when there is no error")
  @Test
  void keepLevelsWithGlobalFix() {
    final String text = "== a ==\n==== b ====\n= c =";

    Assertions.assertThat(applyGlobalFixes(text)).containsExactly(text);
  }

  private List<String> applyGlobalFixes(final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis("Paris", text);
    return algorithm.globalFixes().stream().map(fix -> fix.fixedText().apply(analysis)).toList();
  }

  private List<CheckError> analyze(final String text) {
    return analyze("Paris", text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
