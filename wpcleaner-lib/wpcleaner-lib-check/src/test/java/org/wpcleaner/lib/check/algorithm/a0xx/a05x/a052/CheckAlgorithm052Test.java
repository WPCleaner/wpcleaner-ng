package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a052;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm052Test {

  private static final int ALGORITHM = 52;
  private static final String PARIS = "[[Catégorie:Paris]]";
  private static final String LYON = "[[catégorie:Lyon|clé]]";
  private static final String EMPTY = "[[Catégorie:]]";
  private static final String NICE = "[[Catégorie:Nice]]";
  private static final String DEFAULT_SORT = "{{DEFAULTSORT:Lyon}}";

  @Autowired private CheckAlgorithm052 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report categories before the last title, without replacement")
  @Test
  void reportCategoriesBeforeLastTitle() {
    // GIVEN
    final String text = PARIS + "\n== A ==\nTexte " + LYON + ".\n== B ==\n[[Catégorie:Nice]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int lyonBegin = text.indexOf(LYON);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, PARIS.length(), List.of()),
            new CheckError(ALGORITHM, lyonBegin, lyonBegin + LYON.length(), List.of()));
  }

  @DisplayName("should remove automatically an empty category before the last title")
  @Test
  void removeEmptyCategory() {
    // GIVEN
    final String text = "Texte " + EMPTY + "\n== A ==\n" + EMPTY;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int emptyBegin = text.indexOf(EMPTY);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                emptyBegin,
                emptyBegin + EMPTY.length(),
                List.of(new Replacement("", true))));
  }

  @DisplayName("should not report pages without titles nor categories after the last title")
  @Test
  void ignoreCategoriesAfterLastTitle() {
    // GIVEN
    final String withoutTitle = "Texte " + PARIS + "\n" + LYON;
    final String afterTitle = "== A ==\nTexte\n" + PARIS + "\n" + LYON;
    final String insideTitle = "== A " + PARIS + " ==\nTexte";
    final String notCategories =
        "[[:Catégorie:Paris]] [[Paris]] <nowiki>"
            + PARIS
            + "</nowiki> <!-- "
            + LYON
            + " -->\n== A ==";

    // WHEN
    final List<CheckError> errorsWithoutTitle = analyze(withoutTitle);
    final List<CheckError> errorsAfterTitle = analyze(afterTitle);
    final List<CheckError> errorsInsideTitle = analyze(insideTitle);
    final List<CheckError> errorsNotCategories = analyze(notCategories);

    // THEN
    Assertions.assertThat(errorsWithoutTitle).isEmpty();
    Assertions.assertThat(errorsAfterTitle).isEmpty();
    Assertions.assertThat(errorsInsideTitle).isEmpty();
    Assertions.assertThat(errorsNotCategories).isEmpty();
  }

  @DisplayName(
      "should ignore categories in the templates and parameters given by legacy properties")
  @Test
  void ignoreTemplatesFromLegacy() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of("error_052_ignore_templates_frwiki", "Suivi\nSuivi catégorie|catégorie|2"));

    // WHEN
    final String text = createTextWithTemplates();
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf(PARIS, text.indexOf("{{Autre|")), text.lastIndexOf(PARIS));
  }

  @DisplayName("should ignore categories in the templates and parameters given by YAML")
  @Test
  void ignoreTemplatesFromYaml() {
    // GIVEN
    final String yaml =
        """
        ignore_templates:
          - template: Suivi
        ignore_parameters:
          - template: Suivi catégorie
            parameters: [catégorie, 2]
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of("error_052_prio_frwiki", "3"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));

    // WHEN
    final String text = createTextWithTemplates();
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf(PARIS, text.indexOf("{{Autre|")), text.lastIndexOf(PARIS));
  }

  @DisplayName("should use only the YAML configuration when it exists")
  @Test
  void ignoreLegacyWithYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_052_prio_frwiki", "3", "error_052_ignore_templates_frwiki", "Suivi"),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse("other: true"))));

    // WHEN
    final List<CheckError> errors = analyze("{{Suivi|" + PARIS + "}}\n== A ==");

    // THEN
    Assertions.assertThat(errors).hasSize(1);
  }

  @DisplayName("should move the categories at the end of the page with the global fix")
  @Test
  void moveCategoriesToEnd() {
    // GIVEN
    final String text = "Intro\n" + PARIS + "\n" + LYON + "\nTexte\n== A ==\nFin\n";

    // WHEN
    final List<String> fixedTexts = applyGlobalFixes(text);

    // THEN
    Assertions.assertThat(algorithm.globalFixes())
        .extracting(GlobalFix::label)
        .containsExactly("Move all categories after the last title");
    Assertions.assertThat(fixedTexts)
        .containsExactly("Intro\nTexte\n== A ==\nFin\n" + PARIS + "\n" + LYON);
  }

  @DisplayName(
      "should move the categories with their comment before the first category after the last title")
  @Test
  void moveCategoriesBeforeCategoryAfterLastTitle() {
    // GIVEN
    final String text = PARIS + " <!-- c -->\nTexte\n== A ==\nFin\n" + NICE + "\n[[en:Lyon]]";

    // WHEN
    final List<String> fixedTexts = applyGlobalFixes(text);

    // THEN
    Assertions.assertThat(fixedTexts)
        .containsExactly(
            "Texte\n== A ==\nFin\n" + PARIS + " <!-- c -->\n" + NICE + "\n[[en:Lyon]]");
  }

  @DisplayName("should move the categories before the first language link after the last title")
  @Test
  void moveCategoriesBeforeLanguageLink() {
    // GIVEN
    final String text = PARIS + "\n== A ==\nFin\n[[en:Lyon]]";

    // WHEN
    final List<String> fixedTexts = applyGlobalFixes(text);

    // THEN
    Assertions.assertThat(fixedTexts).containsExactly("== A ==\nFin\n" + PARIS + "\n[[en:Lyon]]");
  }

  @DisplayName("should move the categories after the DEFAULTSORT following the last title")
  @Test
  void moveCategoriesAfterDefaultSort() {
    // GIVEN
    final String text = PARIS + "\n== A ==\nFin\n" + DEFAULT_SORT + "\nTexte";

    // WHEN
    final List<String> fixedTexts = applyGlobalFixes(text);

    // THEN
    Assertions.assertThat(fixedTexts)
        .containsExactly("== A ==\nFin\n" + DEFAULT_SORT + "\n" + PARIS + "\nTexte");
  }

  @DisplayName("should move a simple DEFAULTSORT placed before a moved category")
  @Test
  void moveDefaultSortWithCategories() {
    // GIVEN
    final String simple = DEFAULT_SORT + "\n" + PARIS + "\n== A ==\nFin";
    final String complex = "{{DEFAULTSORT:{{PAGENAME}}}}\n" + PARIS + "\n== A ==\nFin";
    final String withOption = "{{DEFAULTSORT:Lyon|noerror}}\n" + PARIS + "\n== A ==\nFin";
    final String after = PARIS + "\n" + DEFAULT_SORT + "\n== A ==\nFin";

    // WHEN
    final List<String> fixedSimple = applyGlobalFixes(simple);
    final List<String> fixedComplex = applyGlobalFixes(complex);
    final List<String> fixedWithOption = applyGlobalFixes(withOption);
    final List<String> fixedAfter = applyGlobalFixes(after);

    // THEN
    Assertions.assertThat(fixedSimple)
        .containsExactly("== A ==\nFin\n" + DEFAULT_SORT + "\n" + PARIS);
    Assertions.assertThat(fixedComplex)
        .containsExactly("{{DEFAULTSORT:{{PAGENAME}}}}\n== A ==\nFin\n" + PARIS);
    Assertions.assertThat(fixedWithOption)
        .containsExactly("{{DEFAULTSORT:Lyon|noerror}}\n== A ==\nFin\n" + PARIS);
    Assertions.assertThat(fixedAfter).containsExactly(DEFAULT_SORT + "\n== A ==\nFin\n" + PARIS);
  }

  @DisplayName(
      "should not move categories sharing their line, in templates or in include areas, and remove empty ones")
  @Test
  void keepCategoriesNotMovable() {
    // GIVEN
    final String kept =
        "Texte "
            + PARIS
            + "\n"
            + LYON
            + " texte\n{{X|\n"
            + PARIS
            + "\n}}\n<noinclude>\n"
            + LYON
            + "\n</noinclude>\n";
    final String text = kept + EMPTY + "\n== A ==\nFin";

    // WHEN
    final List<String> fixedTexts = applyGlobalFixes(text);
    final List<String> fixedWithoutTitle = applyGlobalFixes(PARIS + "\nFin");

    // THEN
    Assertions.assertThat(fixedTexts).containsExactly(kept + "== A ==\nFin");
    Assertions.assertThat(fixedWithoutTitle).containsExactly(PARIS + "\nFin");
  }

  private static String createTextWithTemplates() {
    return "{{Suivi|"
        + PARIS
        + "}}\n{{Suivi catégorie|catégorie="
        + PARIS
        + "}}\n{{Suivi catégorie|x|"
        + PARIS
        + "}}\n{{Autre|"
        + PARIS
        + "}}\n{{Autre|{{Suivi|"
        + PARIS
        + "}}}}\n{{Suivi catégorie|catégorie=x|autre="
        + PARIS
        + "}}\n== A ==";
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
  }

  private List<String> applyGlobalFixes(final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis("Lyon", text);
    return algorithm.globalFixes().stream().map(fix -> fix.fixedText().apply(analysis)).toList();
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }
}
