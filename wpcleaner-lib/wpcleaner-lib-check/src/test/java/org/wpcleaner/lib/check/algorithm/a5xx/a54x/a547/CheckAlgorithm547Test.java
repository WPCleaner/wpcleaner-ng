package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a547;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm547Test {

  private static final int ALGORITHM = 547;
  private static final String LEGACY_TEMPLATES =
      """
      Arbre|contenu|2
      Vers""";

  @Autowired private CheckAlgorithm547 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(LEGACY_TEMPLATES);
  }

  @DisplayName("should report an empty item of any kind of list")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "*",
        "#",
        ":",
        ";",
        "**",
        "*#:",
        "* \t ",
        "* \u00A0",
        "**\u00A0 \u00A0 ",
        ":\u00A0"
      })
  void detectEmptyItem(final String item) {
    Assertions.assertThat(analyze(item)).containsExactly(error(0, item.length(), true));
  }

  @DisplayName("should not report an item with a content")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "* text",
        "* \u00A0text",
        "* &nbsp;",
        "; \u00A0: definition",
        "*<!-- comment -->",
        "* {{Template}}",
        "; term : definition",
        "; : definition",
        "; term :",
        ":{|\n|}",
        "a*",
        " *",
        "<nowiki>\n*\n</nowiki>",
        "<syntaxhighlight>\n*\n</syntaxhighlight>",
        "<source>\n*\n</source>",
        "<score>\n*\n</score>",
        "<pre>\n*\n</pre>",
        "<!--\n*\n-->"
      })
  void ignoreOtherText(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should only report pages of the main namespace")
  @Test
  void ignoreOtherNamespaces() {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", "*"));

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @CsvSource(
      delimiter = '>',
      textBlock =
          """
          'a\n*\nb' > 'a\n\nb' > true
          'a\n\n*\nb' > 'a\n\nb' > true
          'a\n\n*' > 'a\n' > true
          '*\n\nb' > '\nb' > true
          'a\n*\n\nb' > 'a\n\nb' > true
          '*\n* b' > '* b' > true
          '== T ==\n*\n* b' > '== T ==\n* b' > true
          'a\n*\n* b' > 'a\n* b' > true
          'a\n\n*\n* b' > 'a\n\n* b' > true
          '* a\n*\n* b' > '* a\n* b' > false
          '* a\n*\n# b' > '* a\n# b' > false
          '* a\n*\n: b' > '* a\n: b' > false
          '* a\n*\n; b' > '* a\n; b' > false
          '* a\n*\nb' > '* a\n\nb' > true
          '* a\n*' > '* a\n' > true
          '* a\n* \u00A0\nb' > '* a\n\nb' > true
          '* a\n* \u00A0\n* b' > '* a\n* b' > false
          """)
  @DisplayName("should remove the item and keep the lines around it consistent")
  @ParameterizedTest
  void removeItem(final String text, final String expected, final boolean automatic) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).hasSize(1);
    final CheckError error = errors.getFirst();
    Assertions.assertThat(error.replacements()).containsExactly(new Replacement("", automatic));
    Assertions.assertThat(text.substring(0, error.begin()) + text.substring(error.end()))
        .isEqualTo(expected);
  }

  @DisplayName("should report each of consecutive empty items without overlap")
  @Test
  void detectConsecutiveItems() {
    Assertions.assertThat(analyze("*\n*\n\n*"))
        .containsExactly(error(0, 2, true), error(2, 4, true), error(4, 6, true));
  }

  @DisplayName("should not remove automatically an item of a template, a function or an image")
  @ParameterizedTest
  @ValueSource(strings = {"{{Other|\n*\n}}", "{{#if:x|\n*\n}}", "[[File:A.jpg|thumb|\n*\n]]"})
  void keepItemManualInElements(final String text) {
    Assertions.assertThat(analyze(text))
        .hasSize(1)
        .allSatisfy(
            error ->
                Assertions.assertThat(error.replacements())
                    .containsExactly(new Replacement("", false)));
  }

  @DisplayName("should ignore items in the configured templates and parameters")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{{Vers|\n*\n}}",
        "{{Modèle:vers|texte=\n*\n}}",
        "{{Arbre|contenu=\n*\n}}",
        "{{Arbre|a|\n*\n}}"
      })
  void ignoreConfiguredTemplates(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report items in other parameters or in a template inside an ignored one")
  @ParameterizedTest
  @ValueSource(strings = {"{{Arbre|autre=\n*\n}}", "{{Arbre|\n*\n}}", "{{Vers|{{Other|\n*\n}}}}"})
  void reportItemsInOtherTemplates(final String text) {
    Assertions.assertThat(analyze(text)).hasSize(1);
  }

  @DisplayName("should read the templates from the YAML configuration instead of the legacy one")
  @Test
  void readYamlConfiguration() {
    // GIVEN
    givenYamlConfiguration(
        """
        templates:
          - template: Arbre
            parameters:
              - contenu
          - template:
              - Liste
        """);

    // THEN
    Assertions.assertThat(analyze("{{Arbre|contenu=\n*\n}}")).isEmpty();
    Assertions.assertThat(analyze("{{Liste|x=\n*\n}}")).isEmpty();
    Assertions.assertThat(analyze("{{Arbre|autre=\n*\n}}")).hasSize(1);
    Assertions.assertThat(analyze("{{Vers|\n*\n}}")).hasSize(1);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }

  private static CheckError error(final int begin, final int end, final boolean automatic) {
    return new CheckError(ALGORITHM, begin, end, List.of(new Replacement("", automatic)));
  }

  private void givenLegacyConfiguration(final String templates) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, legacyConfiguration(templates));
  }

  private void givenYamlConfiguration(final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        legacyConfiguration(LEGACY_TEMPLATES)
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }

  private static CheckWikiConfiguration legacyConfiguration(final String templates) {
    return CheckWikiConfiguration.of(
        Map.of("error_547_templates_enwiki", templates), Map.of(), "enwiki");
  }
}
