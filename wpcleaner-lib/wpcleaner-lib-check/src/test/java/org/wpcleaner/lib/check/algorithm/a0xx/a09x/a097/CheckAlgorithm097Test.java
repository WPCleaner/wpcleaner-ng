package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a097;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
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
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm097Test {

  private static final int ALGORITHM = 97;
  private static final String PRIORITY = "error_097_prio_frwiki";
  private static final String TEMPLATES = "error_097_templates_frwiki";

  @Autowired private CheckAlgorithm097 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report a table of contents followed by material before the first heading")
  @Test
  void reportMaterialAfterToc() {
    // GIVEN
    final String text = "a __TOC__ b\n== c ==\nd";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "__TOC__"));
  }

  @DisplayName("should report only the tables of contents followed by material")
  @Test
  void reportOnlyTocsFollowedByMaterial() {
    // GIVEN
    final String text = "__SOMMAIRE__ a __TOC__\n\n== c ==\nd";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "__SOMMAIRE__"));
  }

  @DisplayName("should report nothing for a table of contents followed by whitespace or comments")
  @Test
  void ignoreWhitespaceAndCommentsAfterToc() {
    // GIVEN
    final String text = "a\n__TOC__ \n<!-- b -->\n\t\n== c ==\nd";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report nothing for a table of contents inside or after the first heading")
  @Test
  void ignoreTocInsideOrAfterFirstHeading() {
    // GIVEN
    final String text = "a\n== b __TOC__ ==\nc\n== d ==\n__SOMMAIRE__ e\n== f ==";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report nothing for a page without heading")
  @Test
  void ignorePageWithoutHeading() {
    // GIVEN
    final String text = "a __TOC__ b";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName(
      "should report nothing for other behavior switches or tables of contents in comments")
  @Test
  void ignoreOtherBehaviorSwitchesAndComments() {
    // GIVEN
    final String text = "__NOTOC__ a <!-- __TOC__ --> b <nowiki>__TOC__</nowiki> c\n== d ==";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report the templates of the legacy configuration")
  @Test
  void reportTemplatesWithLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(Map.of(TEMPLATES, "Sommaire à droite\n TOC_left "));
    final String text = "{{sommaire à droite}} {{TOC left|x}} a {{TOC right}} b\n== c ==";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{sommaire à droite}}"), error(text, "{{TOC left|x}}"));
  }

  @DisplayName("should report the templates of the YAML configuration instead of the legacy ones")
  @Test
  void reportTemplatesWithYamlConfiguration() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(PRIORITY, "3", TEMPLATES, "Sommaire à droite"), Map.of(), "frwiki")
            .withParameters(
                Map.of(ALGORITHM, CheckAlgorithmParameters.parse("templates:\n  - TOC right"))));
    final String text = "{{Sommaire à droite}} {{TOC right}} a\n== b ==";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "{{TOC right}}"));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private void givenLegacyConfiguration(final Map<String, String> parameters) {
    final Map<String, String> properties = new HashMap<>(parameters);
    properties.put(PRIORITY, "3");
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private static CheckError error(final String text, final String found) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of());
  }
}
