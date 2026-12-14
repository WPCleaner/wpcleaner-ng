package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a504;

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
class CheckAlgorithm504Test {

  private static final int ALGORITHM = 504;

  @Autowired private CheckAlgorithm504 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report a reference in a title and suggest to remove it")
  @Test
  void reportReferenceInTitle() {
    final String text = "a\n== Title<ref>b</ref> ==\nc";

    final List<CheckError> errors = analyze(text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "== Title<ref>b</ref> ==", new Replacement("== Title ==", false)));
  }

  @DisplayName("should not report references outside titles")
  @Test
  void ignoreReferencesOutsideTitles() {
    final String text = "a<ref>b</ref>\n== Title ==\nc<ref name=\"d\">e</ref>";

    final List<CheckError> errors = analyze(text);

    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report references that are not complete")
  @Test
  void ignoreIncompleteReferences() {
    final String text = "== Title<ref name=\"a\" /> ==\n== Other<ref>b ==";

    final List<CheckError> errors = analyze(text);

    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName(
      "should report each title once, removing everything from the first to the last reference")
  @Test
  void reportEachTitleOnce() {
    final String text = "== A<ref>1</ref> b<ref>2</ref> c ==\n=== D<ref>3</ref> ===";

    final List<CheckError> errors = analyze(text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "== A<ref>1</ref> b<ref>2</ref> c ==", new Replacement("== A c ==", false)),
            error(text, "=== D<ref>3</ref> ===", new Replacement("=== D ===", false)));
  }

  @DisplayName("should suggest to move the references to the configured templates")
  @Test
  void suggestTemplates() {
    givenLegacyConfiguration(
        Map.of(
            "error_504_templates_frwiki",
            "Source de la section|1|false|du site XXX\nSource|texte|true"));
    final String text = "== Title<ref>b</ref> ==";

    final List<CheckError> errors = analyze(text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                text,
                new Replacement(
                    "== Title ==\n{{Source de la section|<!-- du site XXX --> <ref>b</ref>}}",
                    false),
                new Replacement("== Title ==\n{{Source|texte=<ref>b</ref>}}", true),
                new Replacement("== Title ==", false)));
  }

  @DisplayName("should name the first parameter when the references contain an equal sign")
  @Test
  void nameParameterWithEqualSign() {
    givenLegacyConfiguration(Map.of("error_504_templates_frwiki", "Source|1"));
    final String text = "== Title<ref name=\"n\">b</ref> ==";

    final List<CheckError> errors = analyze(text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                text,
                new Replacement("== Title ==\n{{Source|1=<ref name=\"n\">b</ref>}}", false),
                new Replacement("== Title ==", false)));
  }

  @DisplayName("should ignore template configurations without a parameter name")
  @Test
  void ignoreIncompleteTemplates() {
    givenLegacyConfiguration(Map.of("error_504_templates_frwiki", "Source"));
    final String text = "== Title<ref>b</ref> ==";

    final List<CheckError> errors = analyze(text);

    Assertions.assertThat(errors)
        .containsExactly(error(text, text, new Replacement("== Title ==", false)));
  }

  @DisplayName("should read parameters from YAML instead of the legacy configuration")
  @Test
  void readYamlParameters() {
    final String yaml =
        """
        templates:
          - template: Source
            param: 1
            automatic: true
            comment: note
          - template: Other
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_504_templates_frwiki", "Legacy|1"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
    final String text = "== Title<ref>b</ref> ==";

    final List<CheckError> errors = analyze(text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                text,
                new Replacement("== Title ==\n{{Source|<!-- note --> <ref>b</ref>}}", true),
                new Replacement("== Title ==", false)));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private static CheckError error(
      final String text, final String found, final Replacement... replacements) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of(replacements));
  }
}
