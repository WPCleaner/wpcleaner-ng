package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a531;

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
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm531Test {

  private static final int ALGORITHM = 531;
  private static final String TEMPLATES = "error_531_templates_frwiki";
  private static final String TEMPLATES_WITH_PARAMETER =
      "error_531_templates_with_parameter_frwiki";
  private static final String GENERAL_TEMPLATE_GROUPS = "general_template_groups";

  @Autowired private CheckAlgorithm531 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of(), Map.of());
  }

  @DisplayName("should report a reference inside a reference")
  @Test
  void reportNestedReference() {
    // GIVEN
    final String text = "a<ref>b <ref name=\"c\">d</ref> e</ref> f";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, text.indexOf("<ref name"), text.indexOf(" e</ref>"), List.of()));
  }

  @DisplayName("should report a self-closing reference inside a reference")
  @Test
  void reportSelfClosingReferenceInside() {
    // GIVEN
    final String text = "a<ref>b <ref name=\"c\" /> d</ref> e";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, text.indexOf("<ref name"), text.indexOf(" d</ref>"), List.of()));
  }

  @DisplayName("should not report successive references, self-closing ones or references in nowiki")
  @Test
  void ignoreSeparateReferences() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "a<ref>b</ref><ref name=\"c\" /> d<ref>e</ref> <ref><nowiki><ref>f</ref></nowiki></ref>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report each reference nested in a reference")
  @Test
  void reportEachNestedReference() {
    // GIVEN
    final String text = "<ref>a <ref>b</ref> c <ref name=\"d\" /> e</ref><ref>f <ref>g</ref></ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(
            text.indexOf("<ref>b"), text.indexOf("<ref name"), text.lastIndexOf("<ref>g"));
  }

  @DisplayName("should still report a nested reference after an unclosed nowiki")
  @Test
  void reportNestedReferenceAfterUnclosedNowiki() {
    // GIVEN
    final String text = "<nowiki> <ref>a <ref>b</ref></ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("<ref>b"));
  }

  @DisplayName("should ignore references in a nowiki inside a reference after a stray end tag")
  @Test
  void ignoreNowikiAfterStrayEndTag() {
    // WHEN
    final List<CheckError> errors = analyze("<ref></nowiki><nowiki><ref>a</ref></nowiki></ref>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not take a nowiki end tag as the start of an area")
  @Test
  void reportBetweenNowikiEndTags() {
    // GIVEN
    final String text = "<ref></nowiki><ref>a</ref></nowiki></ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("<ref>a"));
  }

  @DisplayName(
      "should end a nowiki area at its own end tag, whatever tags without wiki content it holds")
  @Test
  void reportAfterNowikiHoldingPre() {
    // GIVEN
    final String text = "<ref><nowiki><pre></nowiki><ref>a</ref></pre></ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("<ref>a"));
  }

  @DisplayName("should ignore an end tag without start tag")
  @Test
  void ignoreStrayEndTag() {
    // WHEN
    final List<CheckError> errors = analyze("a</ref> <ref>b</ref>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should sort the nested references and the prohibited templates by position")
  @Test
  void sortErrors() {
    // GIVEN
    givenLegacyConfiguration(Map.of(TEMPLATES, "RFC"), Map.of());
    final String text = "<ref>{{RFC}} <ref>b</ref></ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("{{RFC"), text.indexOf("<ref>b"));
  }

  @DisplayName("should report a prohibited template inside a reference")
  @Test
  void reportProhibitedTemplate() {
    // GIVEN
    givenLegacyConfiguration(Map.of(TEMPLATES, "RFC"), Map.of());
    final String text = "a<ref>b {{RFC|1}} c</ref> {{RFC|2}} {{Autre}} <ref>{{Autre}}</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, text.indexOf("{{RFC|1"), text.indexOf(" c</ref>"), List.of()));
  }

  @DisplayName("should report a prohibited template nested in another template of a reference")
  @Test
  void reportProhibitedTemplateInTemplate() {
    // GIVEN
    givenLegacyConfiguration(Map.of(TEMPLATES, "rfc"), Map.of());
    final String text = "<ref>{{Lien web|titre={{Rfc}}}}</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("{{Rfc"));
  }

  @DisplayName("should report a template without parameter when it does not require one")
  @Test
  void reportProhibitedTemplateWithoutParameter() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(TEMPLATES, "RFC\nAutre", TEMPLATES_WITH_PARAMETER, "Autre"), Map.of());
    final String text = "<ref>{{RFC}}</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("{{RFC"));
  }

  @DisplayName("should report a template requiring a parameter only when it has one")
  @Test
  void reportTemplateWithParameterOnlyWithParameter() {
    // GIVEN
    givenLegacyConfiguration(Map.of(TEMPLATES, "RFC", TEMPLATES_WITH_PARAMETER, "RFC"), Map.of());
    final String text = "<ref>{{RFC}} {{RFC|1}}</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("{{RFC|1"));
  }

  @DisplayName("should read the templates requiring a parameter from YAML")
  @Test
  void readTemplatesWithParameterFromYaml() {
    // GIVEN
    givenYamlConfiguration(
        "groups:\n  - Divers\ntemplates_with_parameter:\n  - Truc",
        Map.of(GENERAL_TEMPLATE_GROUPS, "Divers|Autre|Truc"));
    final String text = "<ref>{{Truc}} {{Autre}} {{Truc|a}}</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("{{Autre"), text.indexOf("{{Truc|a"));
  }

  @DisplayName("should not report a template requiring a parameter when it is not prohibited")
  @Test
  void ignoreTemplateWithParameterNotProhibited() {
    // GIVEN
    givenYamlConfiguration("templates:\n  - RFC\ntemplates_with_parameter:\n  - Autre", Map.of());

    // WHEN
    final List<CheckError> errors = analyze("<ref>{{Autre|1}}</ref>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report nothing about templates without configuration")
  @Test
  void ignoreTemplatesWithoutConfiguration() {
    // WHEN
    final List<CheckError> errors = analyze("<ref>{{RFC|1}}</ref>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should read prohibited template names and groups from the legacy parameter")
  @Test
  void readLegacyGroups() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(TEMPLATES, "RFC\n+Divers"), Map.of(GENERAL_TEMPLATE_GROUPS, "Divers|Autre|Truc"));

    // WHEN
    final List<CheckError> errors = analyze("<ref>{{RFC}} {{Truc}} {{Autre}} {{Ok}}</ref>");

    // THEN
    Assertions.assertThat(errors).hasSize(3);
  }

  @DisplayName("should read prohibited template names and groups from YAML")
  @Test
  void readYamlConfiguration() {
    // GIVEN
    givenYamlConfiguration(
        "templates:\n  - RFC\ngroups:\n  - Divers",
        Map.of(GENERAL_TEMPLATE_GROUPS, "Divers|Autre|Truc"));

    // WHEN
    final List<CheckError> errors = analyze("<ref>{{RFC}} {{Truc}} {{Autre}} {{Ok}}</ref>");

    // THEN
    Assertions.assertThat(errors).hasSize(3);
  }

  @DisplayName("should use only the YAML configuration when it exists")
  @Test
  void ignoreLegacyParametersWithYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(TEMPLATES, "RFC", "error_531_prio_frwiki", "1"), Map.of(), "frwiki")
            .withParameters(
                Map.of(ALGORITHM, CheckAlgorithmParameters.parse("templates:\n  - Autre"))));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, WPCleanerConfiguration.EMPTY);

    // WHEN
    final List<CheckError> errors = analyze("<ref>{{RFC}} {{Autre}}</ref>");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(13);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private void givenLegacyConfiguration(
      final Map<String, String> checkWikiProperties, final Map<String, String> generalProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(checkWikiProperties, Map.of(), "frwiki"));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }

  private void givenYamlConfiguration(
      final String yaml, final Map<String, String> generalProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of("error_531_prio_frwiki", "1"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }
}
