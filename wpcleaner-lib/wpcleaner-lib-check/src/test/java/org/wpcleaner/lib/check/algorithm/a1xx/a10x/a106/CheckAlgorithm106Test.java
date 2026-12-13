package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a106;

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
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm106Test {

  private static final int ALGORITHM = 106;
  private static final String ISSN_TEMPLATES = "general_issn_templates";
  private static final String DEFAULT_ISSN_TEMPLATES = "ISSN|1|true";
  private static final String ISSN = "0378-5955";
  private static final String TEXT_ISSN = "ISSN " + ISSN;

  @Autowired private CheckAlgorithm106 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(ISSN_TEMPLATES, DEFAULT_ISSN_TEMPLATES));
  }

  @DisplayName("should report ISSN with a wrong syntax in the text, with corrections")
  @Test
  void reportWrongSyntaxInText() {
    // WHEN
    final List<CheckError> errors =
        analyze("A ISSN 03785955 b issn 0378-5955 c ISSN: 0378-5955 d ISSN 0378–5955 e");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 15, textOrTemplate(true)),
            new CheckError(ALGORITHM, 18, 32, textOrTemplate(false)),
            new CheckError(ALGORITHM, 35, 50, textOrTemplate(false)),
            new CheckError(ALGORITHM, 53, 67, textOrTemplate(true)));
  }

  @DisplayName("should not report correct ISSN, nor ISSN in DOI or nowiki")
  @Test
  void ignoreCorrectIssn() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISSN 0378-5955 b {{ISSN|0378-5955}} c doi:10.1016/issn0195-6663"
                + " d <nowiki>ISSN 03785955</nowiki> e {{Article|issn=2434-561X}} f");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISSN in an internal or external link")
  @Test
  void reportIssnInLinks() {
    // WHEN
    final List<CheckError> errors =
        analyze("A [[ISSN]] 0378-5955 b [[ISSN 0378-5955]] c [http://x.org ISSN 03785955] d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 20, textOrTemplate(false)),
            new CheckError(ALGORITHM, 23, 41, textOrTemplate(false)),
            new CheckError(ALGORITHM, 58, 71, textOrTemplate(true)));
  }

  @DisplayName("should not report ISSN in the URL of an external link")
  @Test
  void ignoreIssnInUrl() {
    // WHEN
    final List<CheckError> errors = analyze("A [http://x.org/?issn=03785955 Revue] b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ISSN in a free external link following another one in a template")
  @Test
  void ignoreIssnInSecondFreeExternalLinkOfTemplate() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{T|url=http://x.org/a|archive-url=https://y.org/b?issn=03785955}} b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISSN with a no-break space after the prefix")
  @Test
  void reportNoBreakSpaceAfterPrefix() {
    // WHEN
    final List<CheckError> errors = analyze("A ISSN\u00A00378-5955 b");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(Assertions.tuple(2, 16));
  }

  @DisplayName("should suggest only the templates configured as suggested")
  @Test
  void suggestOnlyConfiguredTemplates() {
    // GIVEN
    givenConfiguration(Map.of(ISSN_TEMPLATES, "ISSN|1|false\nLien ISSN|issn,1|true"));

    // WHEN
    final List<CheckError> errors = analyze("A ISSN 03785955 b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                15,
                List.of(
                    new Replacement(TEXT_ISSN, true),
                    new Replacement("{{Lien ISSN|issn=" + ISSN + "}}", false))));
  }

  @DisplayName("should report ISSN with a wrong syntax in template parameters")
  @Test
  void reportWrongSyntaxInTemplateParameters() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{ISSN|03785955}} b {{Article|issn=0378 5955}} c {{Article|issn2=0378-5955x}} d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 9, 17, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 37, 46, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 67, 77, List.of(new Replacement(ISSN, false))));
  }

  @DisplayName("should suggest the ISSN found in a parameter value with extra text")
  @Test
  void suggestValuesFromParameter() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Article|issn=ISSN 03785955}} b {{Article|issn=0378-5955, 2049-3630}} c"
                + " d {{Article|issn=ISSN 2434561X}} e {{Article|issn=0378-5955<!--1-->, 2049-3630}} f");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                17,
                30,
                List.of(new Replacement("03785955", false), new Replacement(ISSN, true))),
            new CheckError(
                ALGORITHM, 50, 70, List.of(new Replacement("0378-5955 |issn2=2049-3630", false))),
            new CheckError(
                ALGORITHM,
                92,
                105,
                List.of(new Replacement("2434561X", false), new Replacement("2434-561X", true))),
            new CheckError(
                ALGORITHM,
                125,
                153,
                List.of(new Replacement("0378-5955<!--1--> |issn2=2049-3630", false))));
  }

  @DisplayName("should not suggest a correction breaking a comment")
  @Test
  void noCorrectionBreakingComment() {
    // WHEN
    final List<CheckError> errors = analyze("A {{ISSN|0378<!-- c -->5955}} b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 9, 27, List.of()));
  }

  @DisplayName(
      "should suggest the parameter value without surrounding text only when it has 8 characters")
  @Test
  void suggestCleanedValues() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Article|issn=(ISSN: 0378-5955)/.}} b {{Article|issn=issn 2434561X}}"
                + " c {{Article|issn=ISSN}} d {{Article|issn=ISSN 0378-59552}}"
                + " e {{Article|issn=ISSN 0378-595}} f {{Article|issn=0378-5955 / 2049-3630 / .}} g");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 17, 36, List.of(new Replacement(ISSN, false))),
            new CheckError(ALGORITHM, 56, 69, List.of(new Replacement("2434561X", false))),
            new CheckError(ALGORITHM, 89, 93, List.of()),
            new CheckError(ALGORITHM, 113, 128, List.of()),
            new CheckError(ALGORITHM, 148, 161, List.of()),
            new CheckError(
                ALGORITHM,
                181,
                206,
                List.of(new Replacement("0378-5955 |issn2=2049-3630", false))));
  }

  @DisplayName("should fix automatically other dashes, dots and tabulations")
  @Test
  void fixOtherSeparators() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{ISSN|0378\u20135955}} b {{ISSN|0378\u20105955}} c {{ISSN|0378.5955}}"
                + " d {{ISSN|0378\t5955}} e");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 9, 18, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 30, 39, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 51, 60, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 72, 81, List.of(new Replacement(ISSN, true))));
  }

  @DisplayName("should suggest corrections of letters looking like digits, without automatic fix")
  @Test
  void suggestLookAlikeCorrections() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{ISSN|O378-5955}} b {{ISSN|2434-56IX}} c ISSN 2434561x d {{ISSN|037B-5955}} e");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 9, 18, List.of(new Replacement(ISSN, false))),
            new CheckError(ALGORITHM, 30, 39, List.of(new Replacement("2434-561X", false))),
            new CheckError(
                ALGORITHM,
                44,
                57,
                List.of(
                    new Replacement("ISSN 2434-561X", false),
                    new Replacement("{{ISSN|2434-561X}}", false))),
            new CheckError(ALGORITHM, 67, 76, List.of(new Replacement(ISSN, false))));
  }

  @DisplayName("should not fix automatically outside articles")
  @Test
  void noAutomaticFixOutsideArticles() {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis("Utilisateur:Test", "A ISSN 03785955 b"));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 2, 15, textOrTemplate(false)));
  }

  @DisplayName("should report ISSN in help needed templates")
  @Test
  void reportHelpNeededTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of(
            ISSN_TEMPLATES,
            DEFAULT_ISSN_TEMPLATES,
            "general_issn_help_needed_templates",
            "ISSN?|1"));

    // WHEN
    final List<CheckError> errors = analyze("A {{ISSN?|03785955}} b {{ISSN?|0378-5955}} c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 10, 18, List.of(new Replacement(ISSN, true))));
  }

  @DisplayName("should ignore values that are not an ISSN in help needed templates")
  @Test
  void ignoreOtherValuesInHelpNeededTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of(
            ISSN_TEMPLATES,
            DEFAULT_ISSN_TEMPLATES,
            "general_issn_help_needed_templates",
            "ISSN?|1"));

    // WHEN
    final List<CheckError> errors = analyze("A {{ISSN?|unknown}} b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report ISSN with misplaced dash, letter after, missing space or semicolon")
  @Test
  void reportOtherWrongSyntaxInText() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISSN 0378-59-55 b ISSN 0378-5955a c ISSN0378-5955 d ISSN; 0378-5955 e ISSN -0378-5955 f"
                + " ISSN 0378- 5955 g");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(
            Assertions.tuple(2, 17),
            Assertions.tuple(20, 34),
            Assertions.tuple(38, 51),
            Assertions.tuple(54, 69),
            Assertions.tuple(72, 87),
            Assertions.tuple(90, 105));
  }

  @DisplayName("should report ISSN whose number is the text of a link following the prefix")
  @Test
  void reportNumberInLinkText() {
    // WHEN
    final List<CheckError> errors =
        analyze("A ISSN [[Revue|0378-5955]] b ISSN [http://x.org 0378-5955] c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 26, textOrTemplate(false)),
            new CheckError(ALGORITHM, 29, 58, textOrTemplate(false)));
  }

  @DisplayName(
      "should not report ISSN in a template name nor at the beginning of a parameter value")
  @Test
  void ignoreTemplateNameAndParameterValueBeginning() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{ISSN 03785955}} b {{Cite|title=ISSN 03785955}}"
                + " c {{Cite|title=Revue ISSN 03785955}} d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 72, 85, textOrTemplate(true)));
  }

  @DisplayName("should report a repeated prefix but not a prefix without number")
  @Test
  void reportRepeatedPrefix() {
    // WHEN
    final List<CheckError> errors = analyze("A ISSN de la revue b ISSN ISSN 0378-5955 c");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 21, 26, List.of()));
  }

  @DisplayName("should not report a link to a section of the ISSN article")
  @Test
  void ignoreLinkToIssnSection() {
    // WHEN
    final List<CheckError> errors = analyze("A [[ISSN#ISSN-L|ISSN-L]] b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report template values with markup or extra dash, but not Wikidata property")
  @Test
  void reportTemplateValuesWithMarkup() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Article|issn={{#Property:P236}}}} b {{Article|issn=<b>03785955</b>}}"
                + " c {{ISSN|0378--5955}} d {{Article|issn=<br>0378-5955,}} e");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 55, 70, List.of()),
            new CheckError(ALGORITHM, 82, 92, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 112, 126, List.of(new Replacement(ISSN, false))));
  }

  @DisplayName("should use the default ISSN template when none is configured")
  @Test
  void useDefaultIssnTemplate() {
    // GIVEN
    givenConfiguration(Map.of());

    // WHEN
    final List<CheckError> errors = analyze("A {{ISSN|03785955}} b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 9, 17, List.of(new Replacement(ISSN, true))));
  }

  @DisplayName("should report once ISSN in the configured parameter of an ISSN template")
  @Test
  void reportConfiguredParameters() {
    // GIVEN
    givenConfiguration(Map.of(ISSN_TEMPLATES, "Article|issn|true\nRevue|num"));

    // WHEN
    final List<CheckError> errors =
        analyze("A {{Article|issn=03785955}} b {{Revue|num=03785955}} c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 17, 25, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 42, 50, List.of(new Replacement(ISSN, true))));
  }

  @DisplayName("should use the configured parameter of help needed templates, 1 by default")
  @Test
  void reportHelpNeededTemplateParameters() {
    // GIVEN
    givenConfiguration(
        Map.of(
            ISSN_TEMPLATES,
            DEFAULT_ISSN_TEMPLATES,
            "general_issn_help_needed_templates",
            "ISSN?|\nAide ISSN|2"));

    // WHEN
    final List<CheckError> errors = analyze("A {{ISSN?|03785955}} b {{Aide ISSN|x|03785955}} c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 10, 18, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 37, 45, List.of(new Replacement(ISSN, true))));
  }

  @DisplayName(
      "should accept missing dash or extra characters in auto dash or auto format templates")
  @Test
  void acceptAutoDashAndAutoFormatTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of(
            ISSN_TEMPLATES,
            DEFAULT_ISSN_TEMPLATES,
            "issn_auto_dash_templates",
            "Dash|issn",
            "issn_auto_format_templates",
            "Format|issn"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Dash|issn=03785955}} b {{Dash|issn=0378 5955}} c {{Format|issn=0378 5955}}"
                + " d {{Other|issn=03785955}} e {{Format|issn=0378-59-55}} f");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 39, 48, List.of(new Replacement(ISSN, true))),
            new CheckError(ALGORITHM, 94, 102, List.of(new Replacement(ISSN, true))));
  }

  @DisplayName("should ignore templates and incorrect ISSN in configured templates")
  @Test
  void ignoreConfiguredTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of(
            ISSN_TEMPLATES,
            DEFAULT_ISSN_TEMPLATES,
            "issn_ignore_templates",
            "Ignored\nPartly|lang|en",
            "issn_ignore_incorrect_templates",
            "Citation|title"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Ignored|issn=03785955}} b {{Partly|lang=en|issn=03785955}}"
                + " c {{Partly|lang=fr|issn=03785955}} d {{Citation|title=Revue issn 03785955}}"
                + " e {{Citation|other=Revue issn 03785955}} f");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(87, 164);
  }

  @DisplayName("should ignore special values and ISSN accepted as written")
  @Test
  void ignoreSpecialValues() {
    // GIVEN
    givenConfiguration(
        Map.of(
            ISSN_TEMPLATES,
            DEFAULT_ISSN_TEMPLATES,
            "issn_special_values",
            "Article|issn|0000-0000x"),
        Map.of("accept_this_as_written_prefix", "{{Accept", "accept_this_as_written_suffix", "}}"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Article|issn=0000-0000x}} b {{Article|issn2=0000-0000x}}"
                + " c {{Article|issn={{Accept|03785955}} }} d {{Article|issn=0000 0000x}} e");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(48, 118);
  }

  @DisplayName("should not report ISSN built by a function in a template page")
  @Test
  void ignoreFunctionInTemplatePage() {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis(
                "Template:Article",
                "A {{ISSN|{{{issn|}}}{{#if:x|y}}}} b {{#invoke:Issn|x|issn 1}}"));

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }

  private void givenConfiguration(final Map<String, String> generalProperties) {
    givenConfiguration(generalProperties, Map.of());
  }

  private void givenConfiguration(
      final Map<String, String> generalProperties, final Map<String, String> userProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(Map.of(), Map.of(), "frwiki"));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(generalProperties, userProperties));
  }

  private static List<Replacement> textOrTemplate(final boolean automatic) {
    return List.of(
        new Replacement(TEXT_ISSN, automatic), new Replacement("{{ISSN|" + ISSN + "}}", false));
  }
}
