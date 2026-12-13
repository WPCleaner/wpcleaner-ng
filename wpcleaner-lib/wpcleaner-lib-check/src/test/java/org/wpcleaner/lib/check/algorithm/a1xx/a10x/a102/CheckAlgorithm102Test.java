package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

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
class CheckAlgorithm102Test {

  private static final int ALGORITHM = 102;
  private static final String PMID_TEMPLATES = "general_pmid_templates";
  private static final String DEFAULT_PMID_TEMPLATES = "PMID|1|true";
  private static final String PMID = "12345";
  private static final String TEXT_PMID = "PMID " + PMID;
  private static final String TEMPLATE_PMID = "{{PMID|" + PMID + "}}";

  @Autowired private CheckAlgorithm102 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(PMID_TEMPLATES, DEFAULT_PMID_TEMPLATES));
  }

  @DisplayName("should report PMID with a wrong syntax in the text, with corrections")
  @Test
  void reportWrongSyntaxInText() {
    // WHEN
    final List<CheckError> errors =
        analyze("A PMID12345 b pmid 12345 c PMID: 12345 d PMID 12345a e PMID 123-45 f");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 11, textOrTemplate()),
            new CheckError(ALGORITHM, 14, 24, textOrTemplate()),
            new CheckError(ALGORITHM, 27, 38, textOrTemplate()),
            new CheckError(ALGORITHM, 41, 51, List.of(new Replacement(TEMPLATE_PMID, false))),
            new CheckError(ALGORITHM, 55, 66, List.of()));
  }

  @DisplayName("should report a PMID prefix without number followed by another PMID")
  @Test
  void reportEmptyPmid() {
    // WHEN
    final List<CheckError> errors = analyze("A PMID PMID 12345 b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 2, 7, List.of()));
  }

  @DisplayName("should not report correct PMID, nor PMID in nowiki or in a parameter name")
  @Test
  void ignoreCorrectPmid() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A PMID 12345 b {{PMID|12345}} c <nowiki>PMID12345</nowiki>"
                + " d {{Article|pmid=12345}} e {{Article|PMID3 = 12345 }} f PMID 12345, g"
                + " {{Article|pmid=}} h {{Pmid:12345|x}} i [[File:PMID 12.jpg|thumb]] j");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report PMID in an internal or external link")
  @Test
  void reportPmidInLinks() {
    // WHEN
    final List<CheckError> errors = analyze("A [[PMID]] 12345 b [[PMID 12345]] c [[PMID]]12345 d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 16, textOrTemplate()),
            new CheckError(ALGORITHM, 19, 33, textOrTemplate()),
            new CheckError(ALGORITHM, 36, 49, textOrTemplate()));
  }

  @DisplayName("should not report PMID in the URL of an external link")
  @Test
  void ignorePmidInUrl() {
    // WHEN
    final List<CheckError> errors = analyze("A [http://x.org/?pmid=12345 Article] b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report external links with a PMID in their text")
  @Test
  void reportExternalLinks() {
    // WHEN
    final List<CheckError> errors =
        analyze("A [http://x.org PMID12345] b [http://x.org Article, PMID 12345] c");

    // THEN
    final String link = "[http://x.org Article], ";
    final String label = "[http:/...], ";
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 16, 25, textOrTemplate()),
            new CheckError(
                ALGORITHM,
                29,
                63,
                List.of(
                    new Replacement(link + TEXT_PMID, label + TEXT_PMID, false),
                    new Replacement(link + TEMPLATE_PMID, label + TEMPLATE_PMID, false))));
  }

  @DisplayName("should report PMID parameters with a wrong value, whatever the template")
  @Test
  void reportWrongPmidParameters() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Article|pmid=123 45}} b {{Article|PMID2=12345x}} c {{Article|pmid=12345 <!-- c -->}}"
                + " d {{Article|pmid=:12345}} e {{Article|pmidx=12x}} f");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 17, 23, List.of()),
            new CheckError(ALGORITHM, 44, 50, List.of()),
            new CheckError(ALGORITHM, 107, 112, List.of()));
  }

  @DisplayName("should ignore PMID parameters holding only comments")
  @Test
  void ignorePmidParametersWithOnlyComments() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{Article|pmid=<!-- c -->}} b {{Article|pmid = <!-- c --> <!-- d -->\n}} c");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should check the configured parameters of PMID templates")
  @Test
  void reportPmidTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of(PMID_TEMPLATES, "PMID|1|true\nLien PMID|id,1|false\nCite|pmid|false\nCite pmid"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{PMID|12 345}} b {{PMID|x}} c {{Lien PMID|id=123-45}} d {{Lien PMID|x|1=1 2}} e"
                + " {{Cite|pmid=1 2}} f {{Cite pmid|1 2}} g");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 9, 15, List.of()),
            new CheckError(ALGORITHM, 48, 54, List.of()),
            new CheckError(ALGORITHM, 75, 78, List.of()),
            new CheckError(ALGORITHM, 95, 98, List.of()),
            new CheckError(ALGORITHM, 115, 118, List.of()));
  }

  @DisplayName("should suggest only the templates configured as suggested")
  @Test
  void suggestOnlyConfiguredTemplates() {
    // GIVEN
    givenConfiguration(Map.of(PMID_TEMPLATES, "PMID|1|false\nLien PMID|1|true"));

    // WHEN
    final List<CheckError> errors = analyze("A PMID:12345 b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                12,
                List.of(
                    new Replacement(TEXT_PMID, false),
                    new Replacement("{{Lien PMID|" + PMID + "}}", false))));
  }

  @DisplayName("should ignore configured templates and PMID accepted as written")
  @Test
  void ignoreConfiguredTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of(
            PMID_TEMPLATES,
            DEFAULT_PMID_TEMPLATES,
            "pmid_ignore_templates",
            "Ignored\nPartly|lang|en"),
        Map.of("accept_this_as_written_prefix", "{{Accept", "accept_this_as_written_suffix", "}}"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Ignored|pmid=123x}} b {{Partly|lang=en|pmid=123x}}"
                + " c {{Partly|lang=fr|pmid=123x}} d {{Article|pmid={{Accept|123x}} }} e");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(79);
  }

  @DisplayName("should not report PMID built by a function in a template page")
  @Test
  void ignoreFunctionInTemplatePage() {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis(
                "Template:Article", "A {{PMID|{{{pmid|}}}}} b {{#invoke:Pmid|x|pmid 1}}"));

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

  private static List<Replacement> textOrTemplate() {
    return List.of(new Replacement(TEXT_PMID, false), new Replacement(TEMPLATE_PMID, false));
  }
}
