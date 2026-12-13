package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a060;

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
class CheckAlgorithm060Test {

  private static final int ALGORITHM = 60;
  private static final String EXTRA_BRACKETS = "]]";

  @Autowired private CheckAlgorithm060 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report the unmatched closing brackets of a parameter with a manual deletion")
  @Test
  void reportUnmatchedClosingBrackets() {
    // GIVEN
    final String text = "Texte {{Modèle|[[Paris]]]]|nom=a]b]}} fin.";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int first = text.indexOf("]]]]") + 2;
    final int second = text.indexOf("a]b") + 1;
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, first, first + 2, List.of(new Replacement("", false))),
            new CheckError(ALGORITHM, second, second + 1, List.of(new Replacement("", false))));
  }

  @DisplayName("should report only the first unmatched closing bracket of each parameter")
  @Test
  void reportFirstUnmatchedBracketOfParameter() {
    // GIVEN
    final String text = "{{Modèle|a] b] [c]]}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(Assertions.tuple(text.indexOf(']'), text.indexOf(']') + 1));
  }

  @DisplayName("should not report balanced brackets in parameters")
  @Test
  void ignoreBalancedBrackets() {
    // GIVEN
    final String text =
        "{{Modèle|[[Paris|la ville]]|[https://example.org lien]|[[Fichier:A.jpg|vignette|[[Lyon]]]]}}"
            + " [[Paris]]] [lien]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore brackets in comments and in tags without wiki content")
  @Test
  void ignoreCommentsAndTags() {
    // GIVEN
    final String text =
        "{{Modèle|a<!-- ] -->|b<nowiki>]</nowiki>|<math>]0,1]</math>"
            + "|<syntaxhighlight lang=\"java\">a[0]]</syntaxhighlight>}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report brackets of nested templates only once, in the nested template")
  @Test
  void reportNestedTemplateOnce() {
    // GIVEN
    final String text = "{{Externe|[{{Interne|[[Paris]]]]}}]}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf("]]]]") + 2;
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(Assertions.tuple(begin, begin + 2));
  }

  @DisplayName(
      "should match a closing bracket with an opening bracket left open in a nested template")
  @Test
  void matchBracketOpenedInNestedTemplate() {
    // GIVEN
    final String text =
        "{{Prononciation API|{{nowrap|[{{Coloré|a}}}}əɹ]}} {{Externe|{{Interne|[[Paris]]}}]}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.lastIndexOf("]}}"));
  }

  @DisplayName("should ignore the templates and parameters given by legacy properties")
  @Test
  void ignoreTemplatesFromLegacy() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_060_ignore_templates_frwiki", "math\nChem|formule|2"));

    // WHEN
    final String text = createTextWithTemplates();
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("autre=x") + "autre=x".length());
  }

  @DisplayName("should ignore the templates and parameters given by YAML")
  @Test
  void ignoreTemplatesFromYaml() {
    // GIVEN
    final String yaml =
        """
        ignore_templates:
          - template: math
        ignore_parameters:
          - template: Chem
            parameters: [formule, 2]
        """;
    givenYamlConfiguration(Map.of("error_060_prio_frwiki", "3"), yaml);

    // WHEN
    final String text = createTextWithTemplates();
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("autre=x") + "autre=x".length());
  }

  @DisplayName("should use only the YAML configuration when it exists")
  @Test
  void ignoreLegacyWithYaml() {
    // GIVEN
    givenYamlConfiguration(
        Map.of("error_060_prio_frwiki", "3", "error_060_ignore_templates_frwiki", "math"),
        """
        ignore_templates:
          - template: Chem
        """);

    // WHEN
    final List<CheckError> errors = analyze("{{Math|a" + EXTRA_BRACKETS + "}} {{Chem|a]}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(8);
  }

  private static String createTextWithTemplates() {
    return "{{Math|]0,1]}} {{Chem|formule=x]|z|y]|autre=x]}}";
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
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
