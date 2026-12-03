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
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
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

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }
}
