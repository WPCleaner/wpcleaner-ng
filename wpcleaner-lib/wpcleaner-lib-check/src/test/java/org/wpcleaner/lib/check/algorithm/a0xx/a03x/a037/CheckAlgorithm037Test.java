package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a037;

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
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm037Test {

  private static final int ALGORITHM = 37;
  private static final String ACTIVE_SPECIAL_CHARACTERS = "error_006_prio_frwiki";
  private static final String LABEL = "Add DEFAULTSORT";
  private static final String CATEGORY = "[[Catégorie:Ville]]";

  @Autowired private CheckAlgorithm037 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(ACTIVE_SPECIAL_CHARACTERS, "3"), Map.of());
  }

  @DisplayName(
      "should add a DEFAULTSORT before the first category for a title with special letters")
  @Test
  void reportTitleWithSpecialLetters() {
    // GIVEN
    final String text = "Texte.\n" + CATEGORY + "\n[[Catégorie:Pays|É]]\n";

    // WHEN
    final List<CheckError> errors = analyze("évian-les-Bains", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                7,
                7 + CATEGORY.length(),
                List.of(
                    new Replacement("{{DEFAULTSORT:Evian-les-Bains}}\n" + CATEGORY, LABEL, true))));
  }

  @DisplayName("should not report titles without special letters in the first characters")
  @Test
  void ignoreSpecialLettersAfterFirstCharacters() {
    // WHEN
    final List<CheckError> errors = analyze("Paris-Plagé", CATEGORY);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should check the title without its namespace")
  @Test
  void ignoreNamespace() {
    // WHEN
    final List<CheckError> withoutSpecial = analyze("Catégorie:Paris", CATEGORY);
    final List<CheckError> withSpecial = analyze("Catégorie:Évian", CATEGORY);

    // THEN
    Assertions.assertThat(withoutSpecial).isEmpty();
    Assertions.assertThat(withSpecial)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Evian}}\n" + CATEGORY, LABEL, true)));
  }

  @DisplayName("should not report pages with a DEFAULTSORT or with sort keys in all categories")
  @Test
  void ignorePagesSorted() {
    // WHEN
    final List<CheckError> withDefaultSort = analyze("Évian", "{{CLEFDETRI:Evian}}\n" + CATEGORY);
    final List<CheckError> withSortKeys = analyze("Évian", "[[Catégorie:Ville|Evian]]");
    final List<CheckError> withoutCategory = analyze("Évian", "Texte.");

    // THEN
    Assertions.assertThat(withDefaultSort).isEmpty();
    Assertions.assertThat(withSortKeys).isEmpty();
    Assertions.assertThat(withoutCategory).isEmpty();
  }

  @DisplayName("should report pages with an empty sort key in a category")
  @Test
  void reportEmptySortKey() {
    // WHEN
    final List<CheckError> errors =
        analyze("Évian", "[[Catégorie:Ville|Evian]]\n[[Catégorie:Pays|]]");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(0);
  }

  @DisplayName("should fix manually categories not alone on their line or before a title")
  @Test
  void fixManually() {
    // WHEN
    final List<CheckError> textBefore = analyze("Évian", "Texte " + CATEGORY);
    final List<CheckError> textAfter = analyze("Évian", "  " + CATEGORY + "  Texte");
    final List<CheckError> beforeTitle = analyze("Évian", CATEGORY + "\n== Titre ==\n");
    final List<CheckError> spaces = analyze("Évian", "Texte\n  " + CATEGORY + "  \nTexte");

    // THEN
    Assertions.assertThat(List.of(textBefore, textAfter, beforeTitle, spaces))
        .flatMap(errors -> errors.stream().flatMap(error -> error.replacements().stream()).toList())
        .extracting(Replacement::automatic)
        .containsExactly(false, false, false, true);
  }

  @DisplayName("should fix automatically redirects with a category on the redirect line")
  @Test
  void fixRedirect() {
    // WHEN
    final List<CheckError> sameLineErrors =
        analyze("Évian", "#REDIRECTION [[Évian-les-Bains]] " + CATEGORY);
    final List<CheckError> nextLineErrors =
        analyze("Évian", "#REDIRECTION [[Évian-les-Bains]]\n" + CATEGORY);

    // THEN
    Assertions.assertThat(sameLineErrors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("\n\n{{DEFAULTSORT:Evian}}\n" + CATEGORY, LABEL, true)));
    Assertions.assertThat(nextLineErrors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Evian}}\n" + CATEGORY, LABEL, true)));
  }

  @DisplayName("should fix manually titles with characters that can't be replaced")
  @Test
  void fixUnknownCharactersManually() {
    // WHEN
    final List<CheckError> errors = analyze("Ωmega", CATEGORY);
    final List<CheckError> mixedErrors = analyze("ÉΩ", CATEGORY);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Ωmega}}\n" + CATEGORY, LABEL, false)));
    Assertions.assertThat(mixedErrors)
        .extracting(CheckError::replacements)
        .containsExactly(List.of(new Replacement("{{DEFAULTSORT:EΩ}}\n" + CATEGORY, LABEL, false)));
  }

  @DisplayName("should use the replacements configured for error 6")
  @Test
  void useConfiguredReplacements() {
    // WHEN
    final List<CheckError> unknownErrors = analyze("Tom&Jerry", CATEGORY);
    givenConfiguration(
        Map.of(
            ACTIVE_SPECIAL_CHARACTERS,
            "3",
            "error_006_replacements_frwiki",
            "&|et|true\no|0|false"),
        Map.of());
    final List<CheckError> errors = analyze("Tom&Jerry", CATEGORY);
    final List<CheckError> beginErrors = analyze("&Co", CATEGORY);

    // THEN
    Assertions.assertThat(unknownErrors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Tom&Jerry}}\n" + CATEGORY, LABEL, false)));
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Tom et Jerry}}\n" + CATEGORY, LABEL, true)));
    Assertions.assertThat(beginErrors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Et Co}}\n" + CATEGORY, LABEL, true)));
  }

  @DisplayName("should keep special letters and fix manually when error 6 is not active")
  @Test
  void keepSpecialLettersWithoutError6() {
    // GIVEN
    givenConfiguration(Map.of(), Map.of());

    // WHEN
    final List<CheckError> errors = analyze("Évian", CATEGORY);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Évian}}\n" + CATEGORY, LABEL, false)));
  }

  @DisplayName("should use the DEFAULTSORT alias configured for WPCleaner")
  @Test
  void useConfiguredAlias() {
    // GIVEN
    givenConfiguration(
        Map.of(ACTIVE_SPECIAL_CHARACTERS, "3"), Map.of("general_defaultsort", "CLEFDETRI:"));
    final String unknownAlias = "TRI";

    // WHEN
    final List<CheckError> errors = analyze("Évian", CATEGORY);
    givenConfiguration(
        Map.of(ACTIVE_SPECIAL_CHARACTERS, "3"), Map.of("general_defaultsort", unknownAlias));
    final List<CheckError> unknownErrors = analyze("Évian", CATEGORY);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(List.of(new Replacement("{{CLEFDETRI:Evian}}\n" + CATEGORY, LABEL, true)));
    Assertions.assertThat(unknownErrors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Evian}}\n" + CATEGORY, LABEL, true)));
  }

  @DisplayName("should read the legacy parameters")
  @Test
  void useLegacyParameters() {
    // GIVEN
    givenConfiguration(
        Map.of(
            ACTIVE_SPECIAL_CHARACTERS,
            "3",
            "error_037_first_characters_frwiki",
            "20",
            "error_037_templates_frwiki",
            "Homonymie\nPortail"),
        Map.of());

    // WHEN
    final List<CheckError> errors = analyze("Paris-Plagé", CATEGORY);
    final List<CheckError> templateErrors = analyze("Évian", "{{portail}}\n" + CATEGORY);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Paris-Plage}}\n" + CATEGORY, LABEL, true)));
    Assertions.assertThat(templateErrors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("{{DEFAULTSORT:Evian}}\n" + CATEGORY, LABEL, false)));
  }

  @DisplayName("should read the YAML parameters instead of the legacy ones")
  @Test
  void useYamlParameters() {
    // GIVEN
    final String yaml =
        """
        first_characters:
          - 20
        templates:
          - Portail
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(
                    ACTIVE_SPECIAL_CHARACTERS,
                    "3",
                    "error_037_first_characters_frwiki",
                    "2",
                    "error_037_templates_frwiki",
                    "Homonymie"),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));

    // WHEN
    final List<CheckError> errors = analyze("Paris-Plagé", "{{Homonymie}}\n" + CATEGORY);
    final List<CheckError> templateErrors = analyze("Paris-Plagé", "{{Portail}}\n" + CATEGORY);

    // THEN
    Assertions.assertThat(List.of(errors, templateErrors))
        .flatMap(list -> list.stream().flatMap(error -> error.replacements().stream()).toList())
        .extracting(Replacement::automatic)
        .containsExactly(true, false);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private void givenConfiguration(
      final Map<String, String> checkWikiProperties, final Map<String, String> generalProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(checkWikiProperties, Map.of(), "frwiki"));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }
}
