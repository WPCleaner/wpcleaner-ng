package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a073;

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
class CheckAlgorithm073Test {

  private static final int ALGORITHM = 73;
  private static final String REASON = "error_073_reason_frwiki";
  private static final String REASON_CHECKSUM = "error_073_reason_checksum_frwiki";
  private static final String REASON_NO_RANGE = "error_073_reason_no_range_frwiki";
  private static final String REASON_RESERVED = "error_073_reason_reserved_frwiki";
  private static final String ISBN_TEMPLATES = "general_isbn_templates";
  private static final String DEFAULT_ISBN_TEMPLATES = "ISBN|1\nOuvrage|isbn,isbn2";
  private static final String HELP_NEEDED_TEMPLATES = "general_isbn_help_needed_templates";
  private static final String HELP_NEEDED_COMMENT = "general_isbn_help_needed_comment";
  private static final String ACCEPT_PREFIX = "accept_this_as_written_prefix";
  private static final String ACCEPT_SUFFIX = "accept_this_as_written_suffix";
  private static final String CHECKSUM_TEXT = "A ISBN 9782266111561 b";
  private static final Map<String, String> REASONS =
      Map.of(
          REASON,
          "Checksum {0} instead of {1}",
          REASON_NO_RANGE,
          "No range",
          REASON_RESERVED,
          "Reserved");

  @Autowired private CheckAlgorithm073 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(), Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES));
  }

  @DisplayName(
      "should report ISBN-13 with a wrong checksum, outside any range or in a reserved one")
  @Test
  void reportIncorrectIsbn13() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISBN 9782266111561 b ISBN 9795000000006 c ISBN 9781060000001 d ISBN 978226611156X e"
                + " ISBN 978-3-04-500000-6 f");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 20, List.of()),
            new CheckError(ALGORITHM, 23, 41, List.of()),
            new CheckError(ALGORITHM, 44, 62, List.of()),
            new CheckError(ALGORITHM, 65, 83, List.of()),
            new CheckError(ALGORITHM, 86, 108, List.of()));
  }

  @DisplayName("should not report correct ISBN-13, ISBN-10 and ISBN without number")
  @Test
  void ignoreCorrectIsbn() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISBN 9782266111560 b ISBN 979-10-90636-07-1 c ISBN 2266111567 d ISBN 978226611156"
                + " e ISBN ISBN f");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ISBN outside the text of an external link")
  @Test
  void ignoreInvalidIsbn() {
    // WHEN
    final List<CheckError> errors = analyze("A [http://example.com/ISBN9782266111561] c");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISBN-13 with a wrong checksum in a template parameter")
  @Test
  void reportIncorrectIsbnInTemplate() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{Ouvrage|isbn=9782266111561}} b {{ISBN|9782266111560}} c");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 17, 30, List.of()));
  }

  @DisplayName("should give the computed and the actual checksum in the reason")
  @Test
  void askForHelpWithChecksumReason() {
    // GIVEN
    givenConfiguration(
        REASONS,
        Map.of(
            HELP_NEEDED_TEMPLATES,
            "ISBN to check||reason|date=today\nCheck ISBN|isbn||extra",
            HELP_NEEDED_COMMENT,
            "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A ISBN 9782266111561 b ISBN 978226611156X c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                20,
                List.of(
                    new Replacement(
                        "{{ISBN to check|9782266111561|reason=Checksum 0 instead of 1|date=today}}",
                        false),
                    new Replacement("{{Check ISBN|isbn=9782266111561|extra}}", false),
                    new Replacement(
                        "ISBN 9782266111561<!-- Wrong ISBN - Checksum 0 instead of 1 -->", false))),
            new CheckError(
                ALGORITHM,
                23,
                41,
                List.of(
                    new Replacement(
                        "{{ISBN to check|978226611156X|reason=Checksum 0 instead of X|date=today}}",
                        false),
                    new Replacement("{{Check ISBN|isbn=978226611156X|extra}}", false),
                    new Replacement(
                        "ISBN 978226611156X<!-- Wrong ISBN - Checksum 0 instead of X -->",
                        false))));
  }

  @DisplayName("should give the reason for ISBN outside any range or in a reserved range")
  @Test
  void askForHelpWithRangeReasons() {
    // GIVEN
    givenConfiguration(REASONS, Map.of(HELP_NEEDED_COMMENT, "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A ISBN 9795000000006 b ISBN 9781060000001 c");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("ISBN 9795000000006<!-- Wrong ISBN - No range -->", false)),
            List.of(new Replacement("ISBN 9781060000001<!-- Wrong ISBN - Reserved -->", false)));
  }

  @DisplayName("should check ranges for an ISBN-13 with a misplaced X")
  @Test
  void checkRangeWithMisplacedX() {
    // GIVEN
    givenConfiguration(REASONS, Map.of(HELP_NEEDED_COMMENT, "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A ISBN 979500X000006 b ISBN 978226X111560 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                20,
                List.of(
                    new Replacement("ISBN 979500X000006<!-- Wrong ISBN - No range -->", false))));
  }

  @DisplayName("should prefer the checksum reason to the general reason")
  @Test
  void preferChecksumReason() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "General", REASON_CHECKSUM, "Checksum {0}/{1}"),
        Map.of(HELP_NEEDED_COMMENT, "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze(CHECKSUM_TEXT);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement("ISBN 9782266111561<!-- Wrong ISBN - Checksum 0/1 -->", false)));
  }

  @DisplayName("should ask for help without the reason when it is not configured")
  @Test
  void askForHelpWithoutReason() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "General"),
        Map.of(HELP_NEEDED_TEMPLATES, "ISBN to check||reason", HELP_NEEDED_COMMENT, "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A ISBN 9795000000006 b ISBN 9781060000001 c");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement("{{ISBN to check|9795000000006}}", false),
                new Replacement("ISBN 9795000000006<!-- Wrong ISBN -->", false)),
            List.of(
                new Replacement("{{ISBN to check|9781060000001}}", false),
                new Replacement("ISBN 9781060000001<!-- Wrong ISBN -->", false)));
  }

  @DisplayName("should ask for help only with a comment for template parameters")
  @Test
  void askForHelpInTemplate() {
    // GIVEN
    givenConfiguration(
        REASONS,
        Map.of(
            ISBN_TEMPLATES,
            DEFAULT_ISBN_TEMPLATES,
            HELP_NEEDED_TEMPLATES,
            "ISBN to check||reason",
            HELP_NEEDED_COMMENT,
            "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A {{Ouvrage|isbn=9782266111561}} b");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement(
                    "9782266111561<!-- Wrong ISBN - Checksum 0 instead of 1 -->", false)));
  }

  @DisplayName("should read the reasons from YAML instead of the legacy properties")
  @Test
  void readReasonsFromYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(REASONS, Map.of(), "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        """
                        reason:
                          - YAML checksum {1} -> {0}
                        reason_no_range:
                          - YAML no range
                        reason_reserved:
                          - YAML reserved
                        """))));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(Map.of(HELP_NEEDED_COMMENT, "Wrong ISBN"), Map.of()));

    // WHEN
    final List<CheckError> errors =
        analyze("A ISBN 9782266111561 b ISBN 9795000000006 c ISBN 9781060000001 d");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement(
                    "ISBN 9782266111561<!-- Wrong ISBN - YAML checksum 1 -> 0 -->", false)),
            List.of(
                new Replacement("ISBN 9795000000006<!-- Wrong ISBN - YAML no range -->", false)),
            List.of(
                new Replacement("ISBN 9781060000001<!-- Wrong ISBN - YAML reserved -->", false)));
  }

  @DisplayName("should not report ISBN inside #invoke")
  @Test
  void ignoreInvoke() {
    // WHEN
    final List<CheckError> errors = analyze("A {{#invoke:Module|f|ISBN 9782266111561}} b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report template parameters accepted as written")
  @Test
  void ignoreAcceptedAsWritten() {
    // GIVEN
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(
            Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES),
            Map.of(ACCEPT_PREFIX, "((", ACCEPT_SUFFIX, "))")));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Ouvrage|isbn=((9782266111561)) <!-- c -->}} b {{Ouvrage|isbn=((9782266111561}} d");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 65, 80, List.of()));
  }

  @DisplayName("should ignore parameters containing functions in the Template namespace")
  @Test
  void ignoreFunctionsInTemplatePage() {
    // GIVEN
    final String text = "{{Ouvrage|isbn=978226611156{{#if:{{{a|}}}|1}}}}";

    // WHEN
    final List<CheckError> templateErrors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Template:Livre", text));
    final List<CheckError> articleErrors = analyze(text);

    // THEN
    Assertions.assertThat(templateErrors).isEmpty();
    Assertions.assertThat(articleErrors)
        .containsExactly(new CheckError(ALGORITHM, 15, 45, List.of()));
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
