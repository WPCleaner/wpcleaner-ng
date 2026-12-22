package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a528;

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

@CheckSpringBootTest
class CheckAlgorithm528Test {

  private static final int ALGORITHM = 528;
  private static final String PMID_TEMPLATES = "general_pmid_templates";
  private static final String PMID_INTERWIKIS = "general_pmid_interwikis";
  private static final String PMID_IGNORE_TEMPLATES = "pmid_ignore_templates";
  private static final String MAGIC_LINKS_IGNORE_PARAMETERS =
      "general_magic_links_ignore_parameters";

  @Autowired private CheckAlgorithm528 algorithm;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should report PMID magic links, with no replacement when nothing is configured")
  @Test
  void reportMagicLinks() {
    // WHEN
    final List<CheckError> errors = analyze("A PMID 12345 b PMID&nbsp;678 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 12, List.of()),
            new CheckError(ALGORITHM, 15, 28, List.of()));
  }

  @DisplayName("should not report ISBN, RFC, PMID without a space or without a number")
  @Test
  void ignoreOtherTexts() {
    // WHEN
    final List<CheckError> errors =
        analyze("ISBN 123456789X a PMID12345 b PMID: 12345 c PMID d xPMID 12345 e PMID 12345x");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report PMID in links, comments, nowiki or the value of a PMID parameter")
  @Test
  void ignoreOtherElements() {
    // GIVEN
    givenConfiguration(Map.of(PMID_TEMPLATES, "Lien PMID|id|true"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "[[PMID 1]] [http://a.org PMID 2] <!-- PMID 3 --> <nowiki>PMID 4</nowiki>"
                + " {{Article|pmid=PMID 5}} {{Article|pmid2=PMID 6}} {{Lien PMID|id=PMID 7}}"
                + " {{Autre|texte=PMID 8}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(160);
  }

  @DisplayName("should report PMID in a template argument that is not a PMID parameter")
  @Test
  void reportInOtherArgument() {
    // WHEN
    final List<CheckError> errors = analyze("{{Citation|texte=PMID 12345}}");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 17, 27, List.of()));
  }

  @DisplayName("should still report a magic link in the parameter of an ignored template")
  @Test
  void reportParameterOfIgnoredTemplate() {
    // GIVEN
    givenConfiguration(Map.of(PMID_IGNORE_TEMPLATES, "Article"));

    // WHEN
    final List<CheckError> errors =
        analyze("{{Article|pmid=PMID 12345}} {{Livre|pmid=PMID 12345}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(15);
  }

  @DisplayName("should not report PMID in the configured parameters of a template")
  @Test
  void ignoreConfiguredParameters() {
    // GIVEN
    givenConfiguration(Map.of(MAGIC_LINKS_IGNORE_PARAMETERS, "Ouvrage|id"));

    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|id=PMID 12345}} PMID 12345");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(26);
  }

  @DisplayName("should suggest the PMID templates marked as suggested, then the interwikis")
  @Test
  void suggestTemplatesThenInterwikis() {
    // GIVEN
    givenConfiguration(
        Map.of(
            PMID_TEMPLATES,
            "PMID|1|true\nLien PMID|id,1|true\nCite|pmid|false",
            PMID_INTERWIKIS,
            "pubmed|PubMed\nwikidata"));

    // WHEN
    final List<CheckError> errors = analyze("A PMID 12345 b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                12,
                List.of(
                    new Replacement("{{PMID|12345}}", false),
                    new Replacement("{{Lien PMID|id=12345}}", false),
                    new Replacement("[[:pubmed:12345|PMID 12345]]", false),
                    new Replacement("[[:wikidata:12345|PMID 12345]]", false))));
  }

  @DisplayName("should not suggest templates not marked as suggested")
  @Test
  void ignoreTemplatesNotSuggested() {
    // GIVEN
    givenConfiguration(Map.of(PMID_TEMPLATES, "PMID|1|false\nCite|pmid"));

    // WHEN
    final List<CheckError> errors = analyze("A PMID 12345 b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 2, 12, List.of()));
  }

  @DisplayName("should not suggest blank interwikis")
  @Test
  void ignoreBlankInterwikis() {
    // GIVEN
    givenConfiguration(Map.of(PMID_INTERWIKIS, "|x\n "));

    // WHEN
    final List<CheckError> errors = analyze("A PMID 12345 b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 2, 12, List.of()));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private void givenConfiguration(final Map<String, String> generalProperties) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }
}
