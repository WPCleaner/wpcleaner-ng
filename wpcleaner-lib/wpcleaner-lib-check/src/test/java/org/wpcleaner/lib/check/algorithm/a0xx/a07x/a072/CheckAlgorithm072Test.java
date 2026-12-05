package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a072;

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
class CheckAlgorithm072Test {

  private static final int ALGORITHM = 72;
  private static final String REASON = "error_072_reason_frwiki";
  private static final String REASON_CHECKSUM = "error_072_reason_checksum_frwiki";
  private static final String REASON_NO_RANGE = "error_072_reason_no_range_frwiki";
  private static final String REASON_RESERVED = "error_072_reason_reserved_frwiki";
  private static final String ISBN_TEMPLATES = "general_isbn_templates";
  private static final String DEFAULT_ISBN_TEMPLATES = "ISBN|1\nOuvrage|isbn,isbn2";
  private static final String HELP_NEEDED_TEMPLATES = "general_isbn_help_needed_templates";
  private static final String HELP_NEEDED_COMMENT = "general_isbn_help_needed_comment";
  private static final String ACCEPT_PREFIX = "accept_this_as_written_prefix";
  private static final String ACCEPT_SUFFIX = "accept_this_as_written_suffix";
  private static final String CHECKSUM_TEXT = "A ISBN 2266111567 b";
  private static final Map<String, String> REASONS =
      Map.of(
          REASON,
          "Checksum {0} instead of {1}",
          REASON_NO_RANGE,
          "No range",
          REASON_RESERVED,
          "Reserved");

  @Autowired private CheckAlgorithm072 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(), Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES));
  }

  @DisplayName(
      "should report ISBN-10 with a wrong checksum, outside any range or in a reserved one")
  @Test
  void reportIncorrectIsbn10() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISBN 2266111567 b ISBN 6700000009 c ISBN 1060000008 d ISBN 2266111060 e"
                + " ISBN 3-04-500000-2 f");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 17, List.of()),
            new CheckError(ALGORITHM, 20, 35, List.of()),
            new CheckError(ALGORITHM, 38, 53, List.of()),
            new CheckError(ALGORITHM, 56, 71, List.of()),
            new CheckError(ALGORITHM, 74, 92, List.of()));
  }

  @DisplayName("should not report correct ISBN-10, ISBN-13 and ISBN without number")
  @Test
  void ignoreCorrectIsbn() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISBN 2266111566 b ISBN 2-266-11106-X c ISBN 978-2-266-11156-1 d ISBN 226611156"
                + " e ISBN ISBN f");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ISBN outside the text of an external link")
  @Test
  void ignoreInvalidIsbn() {
    // WHEN
    final List<CheckError> errors = analyze("A [http://example.com/ISBN2266111567] c");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISBN-10 with a wrong checksum in a template parameter")
  @Test
  void reportIncorrectIsbnInTemplate() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{Ouvrage|isbn=2266111567}} b {{ISBN|2266111566}} c");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 17, 27, List.of()));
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
    final List<CheckError> errors = analyze("A ISBN 2266111567 b ISBN 2266111060 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                17,
                List.of(
                    new Replacement(
                        "{{ISBN to check|2266111567|reason=Checksum 6 instead of 7|date=today}}",
                        false),
                    new Replacement("{{Check ISBN|isbn=2266111567|extra}}", false),
                    new Replacement(
                        "ISBN 2266111567<!-- Wrong ISBN - Checksum 6 instead of 7 -->", false))),
            new CheckError(
                ALGORITHM,
                20,
                35,
                List.of(
                    new Replacement(
                        "{{ISBN to check|2266111060|reason=Checksum X instead of 0|date=today}}",
                        false),
                    new Replacement("{{Check ISBN|isbn=2266111060|extra}}", false),
                    new Replacement(
                        "ISBN 2266111060<!-- Wrong ISBN - Checksum X instead of 0 -->", false))));
  }

  @DisplayName("should give the reason for ISBN outside any range or in a reserved range")
  @Test
  void askForHelpWithRangeReasons() {
    // GIVEN
    givenConfiguration(REASONS, Map.of(HELP_NEEDED_COMMENT, "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A ISBN 6700000009 b ISBN 1060000008 c");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("ISBN 6700000009<!-- Wrong ISBN - No range -->", false)),
            List.of(new Replacement("ISBN 1060000008<!-- Wrong ISBN - Reserved -->", false)));
  }

  @DisplayName("should check ranges for an ISBN-10 with a misplaced X")
  @Test
  void checkRangeWithMisplacedX() {
    // GIVEN
    givenConfiguration(REASONS, Map.of(HELP_NEEDED_COMMENT, "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A ISBN 6700X00009 b ISBN 2266X11566 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                17,
                List.of(new Replacement("ISBN 6700X00009<!-- Wrong ISBN - No range -->", false))));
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
            List.of(new Replacement("ISBN 2266111567<!-- Wrong ISBN - Checksum 6/7 -->", false)));
  }

  @DisplayName("should ask for help without the reason when it is not configured")
  @Test
  void askForHelpWithoutReason() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "General"),
        Map.of(HELP_NEEDED_TEMPLATES, "ISBN to check||reason", HELP_NEEDED_COMMENT, "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A ISBN 6700000009 b ISBN 1060000008 c");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement("{{ISBN to check|6700000009}}", false),
                new Replacement("ISBN 6700000009<!-- Wrong ISBN -->", false)),
            List.of(
                new Replacement("{{ISBN to check|1060000008}}", false),
                new Replacement("ISBN 1060000008<!-- Wrong ISBN -->", false)));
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
    final List<CheckError> errors = analyze("A {{Ouvrage|isbn=2266111567}} b");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement("2266111567<!-- Wrong ISBN - Checksum 6 instead of 7 -->", false)));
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
        analyze("A ISBN 2266111567 b ISBN 6700000009 c ISBN 1060000008 d");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement(
                    "ISBN 2266111567<!-- Wrong ISBN - YAML checksum 7 -> 6 -->", false)),
            List.of(new Replacement("ISBN 6700000009<!-- Wrong ISBN - YAML no range -->", false)),
            List.of(new Replacement("ISBN 1060000008<!-- Wrong ISBN - YAML reserved -->", false)));
  }

  @DisplayName("should not report ISBN inside #invoke")
  @Test
  void ignoreInvoke() {
    // WHEN
    final List<CheckError> errors = analyze("A {{#invoke:Module|f|ISBN 2266111567}} b");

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
        analyze("A {{Ouvrage|isbn=((2266111567)) <!-- c -->}} b {{Ouvrage|isbn=((2266111567}} d");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 62, 74, List.of()));
  }

  @DisplayName("should ignore parameters containing functions in the Template namespace")
  @Test
  void ignoreFunctionsInTemplatePage() {
    // GIVEN
    final String text = "{{Ouvrage|isbn=226611156{{#if:{{{a|}}}|7}}}}";

    // WHEN
    final List<CheckError> templateErrors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Template:Livre", text));
    final List<CheckError> articleErrors = analyze(text);

    // THEN
    Assertions.assertThat(templateErrors).isEmpty();
    Assertions.assertThat(articleErrors)
        .containsExactly(new CheckError(ALGORITHM, 15, 42, List.of()));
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
