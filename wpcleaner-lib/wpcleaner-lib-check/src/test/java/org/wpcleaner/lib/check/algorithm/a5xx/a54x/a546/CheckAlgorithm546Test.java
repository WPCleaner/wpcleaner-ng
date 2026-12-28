package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a546;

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
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm546Test {

  private static final int ALGORITHM = 546;
  private static final String LEGACY_TEMPLATES =
      """
      Homonymie
      Infobox|chromosome
      Palette|*|AEX
      Portail|sport|oui
      Ébauche|1|sport""";

  @Autowired private CheckAlgorithm546 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(LEGACY_TEMPLATES);
  }

  @DisplayName("should report a page without category on its last line")
  @Test
  void detectPageWithoutCategory() {
    // GIVEN
    final String text = "First line\nLast line\n\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf("Last line");
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, begin, begin + "Last line".length(), List.of()));
  }

  @DisplayName("should report an empty page and a page of a single line")
  @Test
  void detectShortPages() {
    Assertions.assertThat(analyze("")).containsExactly(new CheckError(ALGORITHM, 0, 0, List.of()));
    Assertions.assertThat(analyze("Text"))
        .containsExactly(new CheckError(ALGORITHM, 0, 4, List.of()));
  }

  @DisplayName("should not report a page with a category or a redirect")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "Text\n[[Category:Sport]]",
        "Text\n[[category:Sport|key]]",
        "#REDIRECT [[Target]]"
      })
  void ignoreCategorizedPagesAndRedirects(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report a page whose category is not effective")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[:Category:Sport]]",
        "<nowiki>[[Category:Sport]]</nowiki>",
        "<!-- [[Category:Sport]] -->"
      })
  void reportIneffectiveCategories(final String text) {
    Assertions.assertThat(analyze(text)).hasSize(1);
  }

  @DisplayName("should only report pages of the main namespace")
  @Test
  void ignoreOtherNamespaces() {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", "Text"));

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a page with a categorizing template")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{{Homonymie}}",
        "{{ homonymie |x}}",
        "{{Infobox|chromosome=}}",
        "{{Infobox|a|chromosome = 3}}",
        "{{Palette|Other|AEX}}",
        "{{Palette| name = AEX <!---->}}{{Palette| name = AEX }}",
        "{{Portail|sport=oui}}",
        "{{Portail|sport= oui }}",
        "{{Ébauche|sport}}",
        "{{Ébauche|1=sport}}",
        "{{Infobox}}{{Infobox|chromosome=3}}"
      })
  void ignoreCategorizingTemplates(final String template) {
    Assertions.assertThat(analyze("Text\n" + template)).isEmpty();
  }

  @DisplayName("should report a page with templates not meeting the conditions")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{{Other}}",
        "{{Infobox}}",
        "{{Infobox|chromosomes=3}}",
        "{{Palette|AEX2}}",
        "{{Palette}}",
        "{{Portail|sport=non}}",
        "{{Portail|oui}}",
        "{{Ébauche|other|sport}}",
        "<nowiki>{{Homonymie}}</nowiki>"
      })
  void reportOtherTemplates(final String template) {
    Assertions.assertThat(analyze("Text\n" + template)).hasSize(1);
  }

  @DisplayName("should ignore blank fields and spaces around the configured ones")
  @Test
  void stripConfiguredFields() {
    // GIVEN
    givenLegacyConfiguration("Homonymie|\nPortail| sport | oui \nInfobox|chromosome|");

    // WHEN / THEN
    Assertions.assertThat(analyze("{{Homonymie}}")).isEmpty();
    Assertions.assertThat(analyze("{{Portail|sport=oui}}")).isEmpty();
    Assertions.assertThat(analyze("{{Infobox|chromosome=3}}")).isEmpty();
  }

  @DisplayName("should report pages with templates when nothing is configured")
  @Test
  void reportWithoutConfiguration() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.EMPTY);

    // WHEN
    final List<CheckError> errors = analyze("{{Homonymie}}");

    // THEN
    Assertions.assertThat(errors).hasSize(1);
  }

  @DisplayName("should use the YAML configuration instead of the legacy properties")
  @Test
  void useYamlParameters() {
    // GIVEN
    final String yaml =
        """
        templates:
          - template: [Disambiguation, Given name]
          - template: Infobox
            parameters: [taxon, genus]
          - template: Palette
            parameters: "*"
            values: [AMX, ATX]
        """;
    givenYamlParameters(yaml);

    // WHEN / THEN
    Assertions.assertThat(analyze("{{Disambiguation}}")).isEmpty();
    Assertions.assertThat(analyze("{{Given name}}")).isEmpty();
    Assertions.assertThat(analyze("{{Infobox|genus=x}}")).isEmpty();
    Assertions.assertThat(analyze("{{Palette|ATX}}")).isEmpty();
    Assertions.assertThat(analyze("{{Palette|AEX}}")).hasSize(1);
    Assertions.assertThat(analyze("{{Homonymie}}")).hasSize(1);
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
        legacyConfiguration("Homonymie")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }

  private static CheckWikiConfiguration legacyConfiguration(final String templates) {
    return CheckWikiConfiguration.of(
        Map.of("error_546_templates_frwiki", templates), Map.of(), "frwiki");
  }
}
