package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a101;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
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
class CheckAlgorithm101Test {

  private static final int ALGORITHM = 101;

  @Autowired private CheckAlgorithm101 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void resetConfiguration() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should report English ordinal suffixes in <sup> after digits, whatever the case")
  @Test
  void reportEnglishOrdinals() {
    // GIVEN
    final String text = "1<sup>st</sup>, 22<sup>nd</sup>, 3<SUP>RD</SUP> and 104<sup> th </sup>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "1<sup>st</sup>", "1st"),
            error(text, "22<sup>nd</sup>", "22nd"),
            error(text, "3<SUP>RD</SUP>", "3RD"),
            error(text, "104<sup> th </sup>", "104th"));
  }

  @DisplayName("should not report <sup> without digits just before it, or with other contents")
  @Test
  void ignoreOtherSuperscripts() {
    // GIVEN
    final String text = "a<sup>st</sup> 1 <sup>st</sup> 2<sup>er</sup> 3<sup>stx</sup> 4<sup/>th";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ordinals in comments or non wiki content")
  @Test
  void ignoreNonWikiContent() {
    // GIVEN
    final String text = "<!-- 1<sup>st</sup> --> <nowiki>2<sup>nd</sup></nowiki>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ordinals in all namespaces")
  @Test
  void reportInAllNamespaces() {
    // GIVEN
    final String text = "1<sup>st</sup>";

    // WHEN
    final List<CheckError> errors = analyze("Discussion:Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, text, "1st"));
  }

  @DisplayName("should report suffixes from the legacy templates parameter")
  @Test
  void reportLegacyConfiguredSuffixes() {
    // GIVEN
    givenConfiguration(Map.of("error_101_templates_frwiki", "er\nre"));
    final String text = "1<sup>er</sup> 1<sup>re</sup> 2<sup>e</sup>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "1<sup>er</sup>", "1er"), error(text, "1<sup>re</sup>", "1re"));
  }

  @DisplayName("should suggest the replacement from the legacy replacements parameter first")
  @Test
  void suggestLegacyConfiguredReplacements() {
    // GIVEN
    givenConfiguration(
        Map.of(
            "error_101_replacements_frwiki",
            "1st={{1st}}\n 2nd = {{2nd-en}} \n3rd=\n=x\n4th=4th\n1st\n2nd= "));
    final String text =
        "1<sup>st</sup> 2<sup>nd</sup> 3<sup>rd</sup> 4<sup>th</sup> 21<sup>st</sup>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "1<sup>st</sup>", "{{1st}}", "1st"),
            error(text, "2<sup>nd</sup>", "{{2nd-en}}", "2nd"),
            error(text, "3<sup>rd</sup>", "3rd"),
            error(text, "4<sup>th</sup>", "4th"),
            error(text, "21<sup>st</sup>", "21st"));
  }

  @DisplayName("should read suffixes and replacements from the YAML configuration only")
  @Test
  void readYamlConfiguration() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(
                    "error_101_prio_frwiki", "3",
                    "error_101_templates_frwiki", "re",
                    "error_101_replacements_frwiki", "1st={{legacy}}"),
                Map.of(),
                "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        "templates:\n  - er\nreplacements:\n  - 1st={{1st}}\n  - 1er={{1er}}"))));
    final String text = "1<sup>st</sup> 1<sup>er</sup> 1<sup>re</sup>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "1<sup>st</sup>", "{{1st}}", "1st"),
            error(text, "1<sup>er</sup>", "{{1er}}", "1er"));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private void givenConfiguration(final Map<String, String> checkWikiProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(checkWikiProperties, Map.of(), "frwiki"));
  }

  private static CheckError error(
      final String text, final String found, final String... replacements) {
    final int begin = text.indexOf(found);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + found.length(),
        Arrays.stream(replacements)
            .map(replacement -> new Replacement(replacement, false))
            .toList());
  }
}
