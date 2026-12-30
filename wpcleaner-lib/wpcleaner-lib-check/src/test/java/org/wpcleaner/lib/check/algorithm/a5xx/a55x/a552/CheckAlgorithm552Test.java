package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a552;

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
class CheckAlgorithm552Test {

  private static final int ALGORITHM = 552;

  @Autowired private CheckAlgorithm552 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration("");
  }

  @DisplayName("should report a template followed by a closing brace")
  @Test
  void detectTemplate() {
    // GIVEN
    final String text = "Text {{a}}} end";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 5, 11, List.of(removal("{{a}}"))));
  }

  @DisplayName("should suggest a nowiki tag when the braces of the line are balanced")
  @Test
  void suggestNowikiForBalancedLine() {
    // GIVEN
    final String text = "{\n{ {{a}}}\n{{";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .containsExactly(
            new Replacement("{{a}}<nowiki/>}", "{{...}}<nowiki/>}", false), removal("{{a}}"));
  }

  @DisplayName("should suggest a nowiki tag inside the template for a brace in a parameter")
  @Test
  void suggestNowikiInsideParameter() {
    // GIVEN
    final String text = "{{a|{x}}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                9,
                List.of(
                    new Replacement("{{a|{x}<nowiki/>}}", "{{...}<nowiki/>}}", false),
                    new Replacement("{{a|{x}}<nowiki/>}", "{{...}}<nowiki/>}", false),
                    removal("{{a|{x}}"))));
  }

  @DisplayName("should only count the braces of the parameters and of the lines of the template")
  @Test
  void countBracesInScope() {
    Assertions.assertThat(analyze("{{a|b}}} {").getFirst().replacements()).hasSize(2);
    Assertions.assertThat(analyze("{{a|b}}} {").getFirst().replacements().getFirst().label())
        .isEqualTo("{{...}}<nowiki/>}");
    Assertions.assertThat(analyze("{ {{a}}} {").getFirst().replacements())
        .containsExactly(removal("{{a}}"));
    Assertions.assertThat(analyze("{{a|{x}y}}} { {").getFirst().replacements())
        .containsExactly(removal("{{a|{x}y}}"));
  }

  @DisplayName("should report parser functions and variables followed by a closing brace")
  @ParameterizedTest
  @ValueSource(strings = {"{{#if:x|y}}}", "{{PAGENAME}}}", "Text {{!}}}", "{{a}}}}"})
  void detectOtherTransclusions(final String text) {
    Assertions.assertThat(analyze(text)).hasSize(1);
  }

  @DisplayName("should report each template followed by a closing brace in order")
  @Test
  void detectNestedTemplates() {
    // WHEN
    final List<CheckError> errors = analyze("{{PAGENAME}}} {{#if:x|{{a}}} }} {{b|{{c}}} }} {{d}}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(0, 22, 36, 46);
  }

  @DisplayName("should report a template after closed templates")
  @Test
  void reportAfterClosedTemplates() {
    Assertions.assertThat(analyze("{{b}} }} {{a}}}}")).hasSize(1);
    Assertions.assertThat(analyze("<!-- {{ --> <nowiki>{{</nowiki> {{a}}}}")).hasSize(1);
  }

  @DisplayName("should follow the unclosed braces from one template to the next")
  @Test
  void followUnclosedBracesBetweenTemplates() {
    // WHEN
    final List<CheckError> errors = analyze("{{Infobox {{b}}}} {{c}}}} {{Infobox {{d}}}} {{e}}}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(18, 44);
  }

  @DisplayName("should not report braces closing another element")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{{a|{{b}}}}",
        "{{a|{{#if:x|y}}}}",
        "{{#if:x|{{b}}}}",
        "{{{1|{{b}}}}}",
        "{{Infobox {{b}}}}",
        "}} {{Infobox {{b}}}}",
        "{{Infobox {{{1|}}}|x={{b}}}}",
        "{{a}}",
        "{{a}} }",
        "{{{a}}}",
        "{{{a}}}}",
        "<nowiki>{{a}}}</nowiki>",
        "<!-- {{a}}} -->",
        "<math>{{a}}}</math>"
      })
  void ignoreExplainedBraces(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should not report a table end written with the pipe variable")
  @ParameterizedTest
  @ValueSource(strings = {"{{!}}}", "Text\n{{!}}}", "Text\n  {{!}}}"})
  void ignoreTableEnd(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report templates in all namespaces")
  @Test
  void detectInOtherNamespaces() {
    Assertions.assertThat(
            algorithm.analyze(
                PageAnalysisTestFactory.createPageAnalysis("Template:Test", "{{a}}}")))
        .hasSize(1);
  }

  @DisplayName("should not report ignored templates")
  @Test
  void ignoreConfiguredTemplates() {
    // GIVEN
    givenLegacyConfiguration("first name\n!\nPAGENAME");

    // WHEN / THEN
    Assertions.assertThat(analyze("{{First name|x}}}")).isEmpty();
    Assertions.assertThat(analyze("Text {{!}}}")).isEmpty();
    Assertions.assertThat(analyze("{{PAGENAME}}}")).isEmpty();
    Assertions.assertThat(analyze("{{other}}}")).hasSize(1);
  }

  @DisplayName("should use the YAML configuration instead of the legacy properties")
  @Test
  void useYamlParameters() {
    // GIVEN
    givenYamlParameters(
        """
        ignore_templates:
          - Yaml
        """);

    // WHEN / THEN
    Assertions.assertThat(analyze("{{yaml}}}")).isEmpty();
    Assertions.assertThat(analyze("{{legacy}}}")).hasSize(1);
  }

  private static Replacement removal(final String text) {
    return new Replacement(text, "{{...}}", false);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }

  private void givenLegacyConfiguration(final String templates) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, legacyConfiguration(templates));
  }

  private void givenYamlParameters(final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        legacyConfiguration("legacy")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }

  private static CheckWikiConfiguration legacyConfiguration(final String templates) {
    return CheckWikiConfiguration.of(
        Map.of("error_552_ignore_templates_testwiki", templates), Map.of(), "testwiki");
  }
}
