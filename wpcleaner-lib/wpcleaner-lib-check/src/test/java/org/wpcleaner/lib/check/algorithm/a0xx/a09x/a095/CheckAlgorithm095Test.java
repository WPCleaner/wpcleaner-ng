package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a095;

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
class CheckAlgorithm095Test {

  private static final int ALGORITHM = 95;
  private static final String ARTICLE = "Paris";
  private static final String TEXT_WITH_TEMPLATES =
      "{{Notoriété|motif=[[Utilisateur:A]]|[[Utilisateur:B]]}} {{R3R|[[Utilisateur:C]]}}";

  @Autowired private CheckAlgorithm095 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report links to the user and draft namespaces, suggesting their text")
  @Test
  void reportLinksToUserSpace() {
    // GIVEN
    final String text =
        "a [[Utilisateur:A|A]] ([[Discussion utilisateur:A|discuter]]) [[:User:B]]"
            + " [[Brouillon:C]] [[Discussion brouillon:D#e]]";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[Utilisateur:A|A]]", "A"),
            error(text, "[[Discussion utilisateur:A|discuter]]", "discuter"),
            error(text, "[[:User:B]]", "User:B"),
            error(text, "[[Brouillon:C]]", "Brouillon:C"),
            error(text, "[[Discussion brouillon:D#e]]", "Discussion brouillon:D#e"));
  }

  @DisplayName("should report templates transcluded from the user space, without suggestion")
  @Test
  void reportTemplatesFromUserSpace() {
    // GIVEN
    final String text = "a {{Utilisateur:A/Signature}} {{Modèle:B}} {{Brouillon:C|d}}";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "{{Utilisateur:A/Signature}}"), error(text, "{{Brouillon:C|d}}"));
  }

  @DisplayName("should not report links to other namespaces, other wikis or in comments")
  @Test
  void ignoreOtherLinks() {
    // GIVEN
    final String text =
        "[[Paris]] [[Modèle:Utilisateur:A]] [[Wikipédia:A]] [[en:User:A]] [[Utilisateur]]"
            + " <!-- [[Utilisateur:A]] --> <nowiki>[[Utilisateur:B]]</nowiki>";

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should analyze only pages of the main namespace")
  @Test
  void analyzeOnlyMainNamespace() {
    // GIVEN
    final String text = "[[Utilisateur:A]] {{Utilisateur:B}}";

    // WHEN
    final List<CheckError> errors = analyze("Modèle:Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore links in the template parameters of the legacy configuration")
  @Test
  void ignoreLegacyTemplateParameters() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_095_ignore_templates_frwiki", "Notoriété|motif\nR3R|1"));

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, TEXT_WITH_TEMPLATES);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(TEXT_WITH_TEMPLATES.indexOf("[[Utilisateur:B]]"));
  }

  @DisplayName("should ignore links in whole templates of the legacy configuration")
  @Test
  void ignoreLegacyTemplates() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_095_ignore_templates_frwiki", "notoriété"));

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, TEXT_WITH_TEMPLATES);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(TEXT_WITH_TEMPLATES.indexOf("[[Utilisateur:C]]"));
  }

  @DisplayName("should ignore links in templates and parameters of the YAML configuration")
  @Test
  void ignoreYamlTemplates() {
    // GIVEN
    givenYamlConfiguration(
        Map.of("error_095_prio_frwiki", "3"),
        """
        ignore_templates:
          - template: R3R
        ignore_parameters:
          - template: Notoriété
            parameters: [motif]
        """);

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, TEXT_WITH_TEMPLATES);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(TEXT_WITH_TEMPLATES.indexOf("[[Utilisateur:B]]"));
  }

  @DisplayName("should use only the YAML configuration when it exists")
  @Test
  void ignoreLegacyWithYaml() {
    // GIVEN
    givenYamlConfiguration(
        Map.of("error_095_ignore_templates_frwiki", "Notoriété|motif\nR3R|1"),
        """
        ignore_parameters:
          - template: Notoriété
            parameters: [1]
        """);

    // WHEN
    final List<CheckError> errors = analyze(ARTICLE, TEXT_WITH_TEMPLATES);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(
            TEXT_WITH_TEMPLATES.indexOf("[[Utilisateur:A]]"),
            TEXT_WITH_TEMPLATES.indexOf("[[Utilisateur:C]]"));
  }

  private static CheckError error(final String text, final String element) {
    final int begin = text.indexOf(element);
    return new CheckError(ALGORITHM, begin, begin + element.length(), List.of());
  }

  private static CheckError error(final String text, final String link, final String replacement) {
    final int begin = text.indexOf(link);
    return new CheckError(
        ALGORITHM, begin, begin + link.length(), List.of(new Replacement(replacement, false)));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private void givenYamlConfiguration(final Map<String, String> properties, final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(properties, Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }
}
