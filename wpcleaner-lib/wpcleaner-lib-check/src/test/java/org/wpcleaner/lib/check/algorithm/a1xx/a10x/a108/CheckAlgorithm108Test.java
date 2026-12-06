package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a108;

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
class CheckAlgorithm108Test {

  private static final int ALGORITHM = 108;
  private static final String REASON = "error_108_reason_frwiki";
  private static final String REASON_CHECKSUM = "error_108_reason_checksum_frwiki";
  private static final String HELP_NEEDED_TEMPLATES = "general_issn_help_needed_templates";
  private static final String HELP_NEEDED_COMMENT = "general_issn_help_needed_comment";
  private static final String ACCEPT_PREFIX = "accept_this_as_written_prefix";
  private static final String ACCEPT_SUFFIX = "accept_this_as_written_suffix";
  private static final String TEXT = "A ISSN 0378-5954 b";

  @Autowired private CheckAlgorithm108 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(), Map.of());
  }

  @DisplayName("should report ISSN with a wrong checksum in the text")
  @Test
  void reportWrongChecksumInText() {
    // WHEN
    final List<CheckError> errors = analyze("A ISSN 0378-5954 b ISSN 1000-0020 c ISSN 0378-595x d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 16, List.of()),
            new CheckError(ALGORITHM, 19, 33, List.of()),
            new CheckError(ALGORITHM, 36, 50, List.of()));
  }

  @DisplayName("should not report correct ISSN, ISSN with a wrong length or a letter in the number")
  @Test
  void ignoreCorrectChecksum() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISSN 0378-5955 b ISSN 1000-002X c issn 1000-002x d ISSN 0378-595 e ISSN 0378-X955 f"
                + " ISSN ISSN g");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ISSN in the URL of an external link")
  @Test
  void ignoreInvalidIssn() {
    // WHEN
    final List<CheckError> errors = analyze("A [http://example.com/ISSN03785954 b] c");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISSN with a wrong checksum in a template parameter")
  @Test
  void reportWrongChecksumInTemplate() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{Article|issn=0378-5954}} b {{ISSN|0378-5955}} c {{ISSN|1000-0020}} d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 17, 26, List.of()),
            new CheckError(ALGORITHM, 59, 68, List.of()));
  }

  @DisplayName("should count neither comments nor references in the number")
  @Test
  void ignoreCommentsAndReferences() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Article|issn=0378-5955<!-- 1 -->}} b {{Article|issn=0378-5955<ref>1</ref>}}"
                + " c {{Article|issn=0378-595<!-- 5 -->4}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(97);
  }

  @DisplayName("should ask for help with templates and a comment, with the reason")
  @Test
  void askForHelpWithReason() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "Checksum {0} instead of {1}"),
        Map.of(
            HELP_NEEDED_TEMPLATES,
            "ISSN to check||reason|date=today\nCheck ISSN|issn||extra",
            HELP_NEEDED_COMMENT,
            "Wrong ISSN"));

    // WHEN
    final List<CheckError> errors = analyze(TEXT + " ISSN 1000-0020 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                16,
                List.of(
                    new Replacement(
                        "{{ISSN to check|0378-5954|reason=Checksum 5 instead of 4|date=today}}",
                        false),
                    new Replacement("{{Check ISSN|issn=0378-5954|extra}}", false),
                    new Replacement(
                        "ISSN 0378-5954<!-- Wrong ISSN - Checksum 5 instead of 4 -->", false))),
            new CheckError(
                ALGORITHM,
                19,
                33,
                List.of(
                    new Replacement(
                        "{{ISSN to check|1000-0020|reason=Checksum X instead of 0|date=today}}",
                        false),
                    new Replacement("{{Check ISSN|issn=1000-0020|extra}}", false),
                    new Replacement(
                        "ISSN 1000-0020<!-- Wrong ISSN - Checksum X instead of 0 -->", false))));
  }

  @DisplayName("should prefer the checksum reason to the general reason")
  @Test
  void preferChecksumReason() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "General", REASON_CHECKSUM, "Checksum {0}/{1}"),
        Map.of(HELP_NEEDED_COMMENT, "Wrong ISSN"));

    // WHEN
    final List<CheckError> errors = analyze(TEXT);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("ISSN 0378-5954<!-- Wrong ISSN - Checksum 5/4 -->", false)));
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
                new Replacement("{{ISSN to check|0378-5954}}", false),
                new Replacement("ISSN 0378-5954<!-- Wrong ISSN -->", false)));
  }

  @DisplayName("should ask for help only with a comment for template parameters")
  @Test
  void askForHelpInTemplate() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "Checksum {0} instead of {1}"),
        Map.of(HELP_NEEDED_TEMPLATES, "ISSN to check||reason", HELP_NEEDED_COMMENT, "Wrong ISSN"));

    // WHEN
    final List<CheckError> errors = analyze("A {{Article|issn=0378-5954}} b");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement("0378-5954<!-- Wrong ISSN - Checksum 5 instead of 4 -->", false)));
  }

  @DisplayName("should report ISSN in a template asking for help")
  @Test
  void reportHelpRequested() {
    // GIVEN
    givenConfiguration(Map.of(), Map.of(HELP_NEEDED_TEMPLATES, "ISSN to check||reason"));

    // WHEN
    final List<CheckError> errors = analyze("A {{ISSN to check|0378-5954}} b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 18, 27, List.of()));
  }

  @DisplayName("should read the reason from YAML instead of the legacy properties")
  @Test
  void readReasonFromYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(REASON, "Legacy {0}", REASON_CHECKSUM, "Legacy checksum {0}"),
                Map.of(),
                "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        """
                        reason:
                          - Checksum {0} instead of {1}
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
            List.of(
                new Replacement(
                    "ISSN 0378-5954<!-- Wrong ISSN - Checksum 5 instead of 4 -->", false)));
  }

  @DisplayName("should not report ISSN inside #invoke")
  @Test
  void ignoreInvoke() {
    // WHEN
    final List<CheckError> errors = analyze("A {{#invoke:Module|f|ISSN 0378-5954}} b");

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
        analyze("A {{Article|issn=((0378-5954)) <!-- c -->}} b {{Article|issn=((0378-5954}} d");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 61, 72, List.of()));
  }

  @DisplayName("should ignore parameters containing functions in the Template namespace")
  @Test
  void ignoreFunctionsInTemplatePage() {
    // GIVEN
    final String text = "{{Article|issn=0378-5954{{#if:{{{y|}}}|}}}}";

    // WHEN
    final List<CheckError> templateErrors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Template:Revue", text));
    final List<CheckError> articleErrors = analyze(text);

    // THEN
    Assertions.assertThat(templateErrors).isEmpty();
    Assertions.assertThat(articleErrors).extracting(CheckError::begin).containsExactly(15);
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
