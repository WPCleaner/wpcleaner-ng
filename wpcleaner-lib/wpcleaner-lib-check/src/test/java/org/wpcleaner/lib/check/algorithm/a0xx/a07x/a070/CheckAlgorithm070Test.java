package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a070;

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
class CheckAlgorithm070Test {

  private static final int ALGORITHM = 70;
  private static final String REASON = "error_070_reason_frwiki";
  private static final String ISBN_TEMPLATES = "general_isbn_templates";
  private static final String DEFAULT_ISBN_TEMPLATES = "ISBN|1\nOuvrage|isbn,isbn2";
  private static final String HELP_NEEDED_TEMPLATES = "general_isbn_help_needed_templates";
  private static final String HELP_NEEDED_COMMENT = "general_isbn_help_needed_comment";
  private static final String ACCEPT_PREFIX = "accept_this_as_written_prefix";
  private static final String ACCEPT_SUFFIX = "accept_this_as_written_suffix";
  private static final String TEXT = "A ISBN 226611156 b";

  @Autowired private CheckAlgorithm070 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(), Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES));
  }

  @DisplayName("should report ISBN with a wrong length in the text")
  @Test
  void reportWrongLengthInText() {
    // WHEN
    final List<CheckError> errors = analyze("A ISBN 226611156 b ISBN 22661115660 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 16, List.of()),
            new CheckError(ALGORITHM, 19, 35, List.of()));
  }

  @DisplayName("should report ISBN with a wrong length behind an EAN prefix")
  @Test
  void reportWrongLengthBehindEan() {
    // WHEN
    final List<CheckError> errors = analyze("A EAN13 978226611156 b EAN 30176204220 c");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 2, 20, List.of()));
  }

  @DisplayName("should report ISBN with a number label only when it is written correctly")
  @Test
  void reportNumberLabelOnlyWhenCorrect() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISBN-10: 2266111566 b ISBN 13: 978-2-266-11156-0 c"
                + " {{Ouvrage|titre=T|isbn=10: 2266111566}} d {{Ouvrage|titre=T|isbn=10-2266111566}}");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 118, 131, List.of(new Replacement("2266111566", true))));
  }

  @DisplayName("should not report ISBN with 10 or 13 characters, or without number")
  @Test
  void ignoreCorrectLengths() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISBN 2266111566 b ISBN 978-2-266-11156-0 c ISBN 226611156X d ISBN ISBN e"
                + " ISBN 978\u20112\u2011266\u201111156\u20110 f ISBN 2\u2010266\u2010111566 g");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ISBN outside the text of an external link")
  @Test
  void ignoreInvalidIsbn() {
    // WHEN
    final List<CheckError> errors = analyze("A [http://example.com/ISBN226611156] c");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISBN with a wrong length in a template parameter")
  @Test
  void reportWrongLengthInTemplate() {
    // WHEN
    final List<CheckError> errors = analyze("A {{Ouvrage|isbn=226611156}} b {{ISBN|22661115}} c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 17, 26, List.of()),
            new CheckError(ALGORITHM, 38, 46, List.of()));
  }

  @DisplayName("should suggest splitting several ISBN in a template parameter")
  @Test
  void suggestSeveralValues() {
    // WHEN
    final List<CheckError> errors = analyze("A {{Ouvrage|isbn=2266111566 9782266111560}} b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                17,
                41,
                List.of(new Replacement("2266111566 |isbn2=9782266111560", false))));
  }

  @DisplayName("should suggest a single ISBN automatically when it is valid")
  @Test
  void suggestSingleValue() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{Ouvrage|isbn=13-9782266111560}} b {{Ouvrage|isbn=13-9782266111561}} c");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("9782266111560", true)),
            List.of(new Replacement("9782266111561", false)));
  }

  @DisplayName("should ask for help with templates and a comment, with the reason")
  @Test
  void askForHelpWithReason() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "Length is {0}"),
        Map.of(
            HELP_NEEDED_TEMPLATES,
            "ISBN to check||reason|date=today\nCheck ISBN|isbn||extra",
            HELP_NEEDED_COMMENT,
            "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze(TEXT);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                16,
                List.of(
                    new Replacement(
                        "{{ISBN to check|226611156|reason=Length is 9|date=today}}", false),
                    new Replacement("{{Check ISBN|isbn=226611156|extra}}", false),
                    new Replacement("ISBN 226611156<!-- Wrong ISBN - Length is 9 -->", false))));
  }

  @DisplayName("should ask for help without the reason when it is not configured")
  @Test
  void askForHelpWithoutReason() {
    // GIVEN
    givenConfiguration(
        Map.of(),
        Map.of(HELP_NEEDED_TEMPLATES, "ISBN to check||reason", HELP_NEEDED_COMMENT, "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze(TEXT);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(
                new Replacement("{{ISBN to check|226611156}}", false),
                new Replacement("ISBN 226611156<!-- Wrong ISBN -->", false)));
  }

  @DisplayName("should ask for help only with a comment for template parameters")
  @Test
  void askForHelpInTemplate() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "Length is {0}"),
        Map.of(
            ISBN_TEMPLATES,
            DEFAULT_ISBN_TEMPLATES,
            HELP_NEEDED_TEMPLATES,
            "ISBN to check||reason",
            HELP_NEEDED_COMMENT,
            "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A {{Ouvrage|isbn=226611156}} b");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("226611156<!-- Wrong ISBN - Length is 9 -->", false)));
  }

  @DisplayName("should report ISBN in a template asking for help")
  @Test
  void reportHelpRequested() {
    // GIVEN
    givenConfiguration(Map.of(), Map.of(HELP_NEEDED_TEMPLATES, "ISBN to check||reason"));

    // WHEN
    final List<CheckError> errors = analyze("A {{ISBN to check|226611156}} b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 18, 27, List.of()));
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
        new WPCleanerConfiguration(Map.of(HELP_NEEDED_COMMENT, "Wrong ISBN"), Map.of()));

    // WHEN
    final List<CheckError> errors = analyze(TEXT);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("ISBN 226611156<!-- Wrong ISBN - Length is 9 -->", false)));
  }

  @DisplayName("should not report ISBN inside #invoke")
  @Test
  void ignoreInvoke() {
    // WHEN
    final List<CheckError> errors = analyze("A {{#invoke:Module|f|ISBN 226611156}} b");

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
        analyze("A {{Ouvrage|isbn=((226611156)) <!-- c -->}} b {{Ouvrage|isbn=((226611156}} d");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 61, 72, List.of()));
  }

  @DisplayName("should ignore parameters containing functions in the Template namespace")
  @Test
  void ignoreFunctionsInTemplatePage() {
    // GIVEN
    final String text = "{{Ouvrage|isbn=226611156{{#if:{{{x|}}}|1}}}}";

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
