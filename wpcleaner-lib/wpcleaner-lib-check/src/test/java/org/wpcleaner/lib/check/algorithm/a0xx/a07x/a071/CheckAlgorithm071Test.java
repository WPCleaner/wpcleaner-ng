package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a071;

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
class CheckAlgorithm071Test {

  private static final int ALGORITHM = 71;
  private static final String REASON = "error_071_reason_frwiki";
  private static final String ISBN_TEMPLATES = "general_isbn_templates";
  private static final String DEFAULT_ISBN_TEMPLATES = "ISBN|1\nOuvrage|isbn,isbn2";
  private static final String HELP_NEEDED_TEMPLATES = "general_isbn_help_needed_templates";
  private static final String HELP_NEEDED_COMMENT = "general_isbn_help_needed_comment";
  private static final String ACCEPT_PREFIX = "accept_this_as_written_prefix";
  private static final String ACCEPT_SUFFIX = "accept_this_as_written_suffix";
  private static final String TEXT = "A ISBN 2266X11566 b";

  @Autowired private CheckAlgorithm071 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(), Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES));
  }

  @DisplayName("should report ISBN with X elsewhere than at the end of an ISBN-10")
  @Test
  void reportMisplacedX() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISBN 2266X11566 b ISBN 226611156X c ISBN 978226611156X d ISBN 226611156x e"
                + " ISBN 22661115XX f");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 17, List.of()),
            new CheckError(ALGORITHM, 38, 56, List.of()),
            new CheckError(ALGORITHM, 77, 92, List.of()));
  }

  @DisplayName("should not report ISBN without X or with X ending an ISBN-10")
  @Test
  void ignoreCorrectX() {
    // WHEN
    final List<CheckError> errors =
        analyze("A ISBN 2266111566 b ISBN 978-2-266-11156-0 c ISBN 2-266-11156-X d ISBN ISBN e");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ISBN outside the text of an external link")
  @Test
  void ignoreInvalidIsbn() {
    // WHEN
    final List<CheckError> errors = analyze("A [http://example.com/ISBN2266X11566] c");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISBN with a misplaced X in a template parameter")
  @Test
  void reportMisplacedXInTemplate() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{Ouvrage|isbn=2266X11566}} b {{ISBN|226611156X}} c");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 17, 27, List.of()));
  }

  @DisplayName("should ask for help with templates and a comment, with the reason")
  @Test
  void askForHelpWithReason() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "Misplaced X"),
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
                17,
                List.of(
                    new Replacement(
                        "{{ISBN to check|2266X11566|reason=Misplaced X|date=today}}", false),
                    new Replacement("{{Check ISBN|isbn=2266X11566|extra}}", false),
                    new Replacement("ISBN 2266X11566<!-- Wrong ISBN - Misplaced X -->", false))));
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
                new Replacement("{{ISBN to check|2266X11566}}", false),
                new Replacement("ISBN 2266X11566<!-- Wrong ISBN -->", false)));
  }

  @DisplayName("should ask for help only with a comment for template parameters")
  @Test
  void askForHelpInTemplate() {
    // GIVEN
    givenConfiguration(
        Map.of(REASON, "Misplaced X"),
        Map.of(
            ISBN_TEMPLATES,
            DEFAULT_ISBN_TEMPLATES,
            HELP_NEEDED_TEMPLATES,
            "ISBN to check||reason",
            HELP_NEEDED_COMMENT,
            "Wrong ISBN"));

    // WHEN
    final List<CheckError> errors = analyze("A {{Ouvrage|isbn=2266X11566}} b");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("2266X11566<!-- Wrong ISBN - Misplaced X -->", false)));
  }

  @DisplayName("should read the reason from YAML instead of the legacy property")
  @Test
  void readReasonFromYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of(REASON, "Legacy reason"), Map.of(), "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        """
                        reason:
                          - Misplaced X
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
            List.of(new Replacement("ISBN 2266X11566<!-- Wrong ISBN - Misplaced X -->", false)));
  }

  @DisplayName("should not report ISBN inside #invoke")
  @Test
  void ignoreInvoke() {
    // WHEN
    final List<CheckError> errors = analyze("A {{#invoke:Module|f|ISBN 2266X11566}} b");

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
        analyze("A {{Ouvrage|isbn=((2266X11566)) <!-- c -->}} b {{Ouvrage|isbn=((2266X11566}} d");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 62, 74, List.of()));
  }

  @DisplayName("should ignore parameters containing functions in the Template namespace")
  @Test
  void ignoreFunctionsInTemplatePage() {
    // GIVEN
    final String text = "{{Ouvrage|isbn=2266X11566{{#if:{{{x|}}}|1}}}}";

    // WHEN
    final List<CheckError> templateErrors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Template:Livre", text));
    final List<CheckError> articleErrors = analyze(text);

    // THEN
    Assertions.assertThat(templateErrors).isEmpty();
    Assertions.assertThat(articleErrors)
        .containsExactly(new CheckError(ALGORITHM, 15, 43, List.of()));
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
