package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a107;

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
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm107Test {

  private static final int ALGORITHM = 107;
  private static final String REASON = "error_107_reason_frwiki";
  private static final String HELP_NEEDED_TEMPLATES = "general_issn_help_needed_templates";
  private static final String HELP_NEEDED_COMMENT = "general_issn_help_needed_comment";
  private static final String ACCEPT_PREFIX = "accept_this_as_written_prefix";
  private static final String ACCEPT_SUFFIX = "accept_this_as_written_suffix";
  private static final String TEXT = "A ISSN 0378-595 b";

  @Autowired private CheckAlgorithm107 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(), Map.of());
  }

  @DisplayName("should report ISSN with a wrong length in the text")
  @Test
  void reportWrongLengthInText() {
    // WHEN
    final List<CheckError> errors = analyze("A ISSN 0378-595 b ISSN 0378-59555 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 15, List.of()),
            new CheckError(ALGORITHM, 18, 33, List.of()));
  }

  @DisplayName("should not report ISSN with 8 characters, or without number")
  @Test
  void ignoreCorrectLength() {
    // WHEN
    final List<CheckError> errors =
        analyze("A ISSN 0378-5955 b ISSN 2434-561X c issn 2434561x d ISSN ISSN e");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ISSN in the URL of an external link")
  @Test
  void ignoreInvalidIssn() {
    // WHEN
    final List<CheckError> errors = analyze("A [http://example.com/ISSN0378595 b] c");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISSN with a wrong length in a template parameter")
  @Test
  void reportWrongLengthInTemplate() {
    // WHEN
    final List<CheckError> errors = analyze("A {{Article|issn=0378-595}} b {{ISSN|0378-59555}} c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 17, 25, List.of()),
            new CheckError(ALGORITHM, 37, 47, List.of()));
  }

  @DisplayName("should count neither comments nor references in the length")
  @Test
  void ignoreCommentsAndReferences() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Article|issn=0378-5955<!-- 1 -->}} b {{Article|issn=0378-5955<ref>1</ref>}}"
                + " c {{Article|issn=0378-595<!-- 5 -->}}");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 97, 105, List.of()));
  }

  @DisplayName("should suggest splitting several ISSN in a template parameter")
  @Test
  void suggestSeveralValues() {
    // WHEN
    final List<CheckError> errors = analyze("A {{Article|issn=0378-5955 2434-561X}} b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 17, 36, List.of(new Replacement("0378-5955 |issn2=2434-561X", false))));
  }

  @DisplayName("should ask for help with templates and a comment, with the reason")
  @Test
  void askForHelpWithReason() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "Length is {0}"),
        Map.of(
            HELP_NEEDED_TEMPLATES,
            "ISSN to check||reason|date=today\nCheck ISSN|issn||extra",
            HELP_NEEDED_COMMENT,
            "Wrong ISSN"));

    // WHEN
    final List<CheckError> errors = analyze(TEXT);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                15,
                List.of(
                    new Replacement(
                        "{{ISSN to check|0378-595|reason=Length is 7|date=today}}", false),
                    new Replacement("{{Check ISSN|issn=0378-595|extra}}", false),
                    new Replacement("ISSN 0378-595<!-- Wrong ISSN - Length is 7 -->", false))));
  }

  @DisplayName("should ask for help without the reason when it is not configured")
  @Test
  void askForHelpWithoutReason() {
    // GIVEN
    givenConfiguration(
        Map.of(),
        Map.of(HELP_NEEDED_TEMPLATES, "ISSN to check||reason", HELP_NEEDED_COMMENT, "Wrong ISSN"));

    // WHEN
    final List<CheckError> errors = analyze(TEXT);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement("{{ISSN to check|0378-595}}", false),
                new Replacement("ISSN 0378-595<!-- Wrong ISSN -->", false)));
  }

  @DisplayName("should ask for help only with a comment for template parameters")
  @Test
  void askForHelpInTemplate() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "Length is {0}"),
        Map.of(HELP_NEEDED_TEMPLATES, "ISSN to check||reason", HELP_NEEDED_COMMENT, "Wrong ISSN"));

    // WHEN
    final List<CheckError> errors = analyze("A {{Article|issn=0378-59555}} b");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("0378-59555<!-- Wrong ISSN - Length is 9 -->", false)));
  }

  @DisplayName("should report ISSN in a template asking for help")
  @Test
  void reportHelpRequested() {
    // GIVEN
    givenConfiguration(Map.of(), Map.of(HELP_NEEDED_TEMPLATES, "ISSN to check||reason"));

    // WHEN
    final List<CheckError> errors = analyze("A {{ISSN to check|0378-595}} b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 18, 26, List.of()));
  }

  @DisplayName("should read the reason from YAML instead of the legacy property")
  @Test
  void readReasonFromYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of(REASON, "Legacy {0}"), Map.of(), "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        """
                        reason:
                          - Length is {0}
                        """))));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(Map.of(HELP_NEEDED_COMMENT, "Wrong ISSN"), Map.of()));

    // WHEN
    final List<CheckError> errors = analyze(TEXT);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("ISSN 0378-595<!-- Wrong ISSN - Length is 7 -->", false)));
  }

  @DisplayName("should not report ISSN inside #invoke")
  @Test
  void ignoreInvoke() {
    // WHEN
    final List<CheckError> errors = analyze("A {{#invoke:Module|f|ISSN 0378-595}} b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report template parameters accepted as written")
  @Test
  void ignoreAcceptedAsWritten() {
    // GIVEN
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(Map.of(), Map.of(ACCEPT_PREFIX, "((", ACCEPT_SUFFIX, "))")));

    // WHEN
    final List<CheckError> errors =
        analyze("A {{Article|issn=((0378-595)) <!-- c -->}} b {{Article|issn=((0378-595}} d");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 60, 70, List.of()));
  }

  @DisplayName("should ignore parameters containing functions in the Template namespace")
  @Test
  void ignoreFunctionsInTemplatePage() {
    // GIVEN
    final String text = "{{Article|issn=0378-595{{#if:{{{x|}}}|1}}}}";

    // WHEN
    final List<CheckError> templateErrors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Template:Revue", text));
    final List<CheckError> articleErrors = analyze(text);

    // THEN
    Assertions.assertThat(templateErrors).isEmpty();
    Assertions.assertThat(articleErrors)
        .containsExactly(new CheckError(ALGORITHM, 15, 41, List.of()));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }

  private void givenConfiguration(
      final Map<String, String> checkWikiProperties, final Map<String, String> generalProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(checkWikiProperties, Map.of(), "frwiki"));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }
}
