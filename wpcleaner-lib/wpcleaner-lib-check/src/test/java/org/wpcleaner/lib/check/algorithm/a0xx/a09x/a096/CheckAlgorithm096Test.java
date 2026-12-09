package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a096;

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
class CheckAlgorithm096Test {

  private static final int ALGORITHM = 96;
  private static final String PRIORITY = "error_096_prio_frwiki";
  private static final String TEMPLATES = "error_096_templates_frwiki";

  @Autowired private CheckAlgorithm096 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report a table of contents after the first heading, without replacement")
  @Test
  void reportTocAfterFirstHeading() {
    // GIVEN
    final String text = "a\n== b ==\nc __TOC__ d\n== e ==\n__SOMMAIRE__";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "__TOC__"), error(text, "__SOMMAIRE__"));
  }

  @DisplayName("should report a table of contents inside the first heading")
  @Test
  void reportTocInsideFirstHeading() {
    // GIVEN
    final String text = "a\n== b __TOC__ ==\nc";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "__TOC__"));
  }

  @DisplayName("should report nothing for a table of contents before the first heading")
  @Test
  void ignoreTocBeforeFirstHeading() {
    // GIVEN
    final String text = "a __TOC__\n== b ==\nc";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report nothing for a page without heading")
  @Test
  void ignorePageWithoutHeading() {
    // GIVEN
    final String text = "a __TOC__ {{Sommaire à droite}}";
    givenLegacyConfiguration(Map.of(TEMPLATES, "Sommaire à droite"));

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
    final String text = "a\n== b ==\n__NOTOC__ <!-- __TOC__ --> <nowiki>__TOC__</nowiki>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report the templates of the legacy configuration after the first heading")
  @Test
  void reportTemplatesWithLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(Map.of(TEMPLATES, "Sommaire à droite\n TOC_left "));
    final String text =
        "{{Sommaire à droite}}\n== b ==\n{{sommaire à droite}} {{TOC left|x}} __TOC__ {{TOC right}}";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "{{sommaire à droite}}"),
            error(text, "{{TOC left|x}}"),
            error(text, "__TOC__"));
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
    final String text = "a\n== b ==\n{{Sommaire à droite}} {{TOC right}}";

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
