package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a530;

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
class CheckAlgorithm530Test {

  private static final int ALGORITHM = 530;
  private static final String RFC_TEMPLATES = "general_rfc_templates";
  private static final String RFC_INTERWIKIS = "general_rfc_interwikis";
  private static final String RFC_IGNORE_TEMPLATES = "rfc_ignore_templates";
  private static final String MAGIC_LINKS_IGNORE_PARAMETERS =
      "general_magic_links_ignore_parameters";

  @Autowired private CheckAlgorithm530 algorithm;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should report RFC magic links, with no replacement when nothing is configured")
  @Test
  void reportMagicLinks() {
    // WHEN
    final List<CheckError> errors = analyze("A RFC 2616 b RFC&nbsp;822 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 10, List.of()),
            new CheckError(ALGORITHM, 13, 25, List.of()));
  }

  @DisplayName("should not report ISBN, PMID, RFC without a space or without a number")
  @Test
  void ignoreOtherTexts() {
    // WHEN
    final List<CheckError> errors =
        analyze("ISBN 123456789X a PMID 12345 b RFC2616 c RFC: 2616 d RFC e xRFC 2616 f RFC 2616x");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report RFC in links, comments, nowiki or the value of an RFC parameter")
  @Test
  void ignoreOtherElements() {
    // GIVEN
    givenConfiguration(Map.of(RFC_TEMPLATES, "Lien RFC|id|true"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "[[RFC 1]] [http://a.org RFC 2] <!-- RFC 3 --> <nowiki>RFC 4</nowiki>"
                + " {{Article|rfc=RFC 5}} {{Article|rfc2=RFC 6}} {{Lien RFC|id=RFC 7}}"
                + " {{Autre|texte=RFC 8}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(150);
  }

  @DisplayName("should report RFC in a template argument that is not an RFC parameter")
  @Test
  void reportInOtherArgument() {
    // WHEN
    final List<CheckError> errors = analyze("{{Citation|texte=RFC 2616}}");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 17, 25, List.of()));
  }

  @DisplayName("should still report a magic link in the parameter of an ignored template")
  @Test
  void reportParameterOfIgnoredTemplate() {
    // GIVEN
    givenConfiguration(Map.of(RFC_IGNORE_TEMPLATES, "Article"));

    // WHEN
    final List<CheckError> errors = analyze("{{Article|rfc=RFC 2616}} {{Livre|rfc=RFC 2616}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(14);
  }

  @DisplayName("should not report RFC nested in the configured parameters of a template")
  @Test
  void ignoreConfiguredParameters() {
    // GIVEN
    givenConfiguration(Map.of(MAGIC_LINKS_IGNORE_PARAMETERS, "Lien web|titre"));

    // WHEN
    final List<CheckError> errors =
        analyze("{{Lien web|titre={{nobr|RFC 1321}}}} {{nobr|RFC 1322}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(44);
  }

  @DisplayName("should suggest the RFC templates marked as suggested, then the interwikis")
  @Test
  void suggestTemplatesThenInterwikis() {
    // GIVEN
    givenConfiguration(
        Map.of(
            RFC_TEMPLATES,
            "RFC|1|true\nLien RFC|id,1|true\nCite|rfc|false",
            RFC_INTERWIKIS,
            "ietf|IETF\nwikidata"));

    // WHEN
    final List<CheckError> errors = analyze("A RFC 2616 b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                10,
                List.of(
                    new Replacement("{{RFC|2616}}", false),
                    new Replacement("{{Lien RFC|id=2616}}", false),
                    new Replacement("[[:ietf:2616|RFC 2616]]", false),
                    new Replacement("[[:wikidata:2616|RFC 2616]]", false))));
  }

  @DisplayName("should not suggest templates not marked as suggested")
  @Test
  void ignoreTemplatesNotSuggested() {
    // GIVEN
    givenConfiguration(Map.of(RFC_TEMPLATES, "RFC|1|false\nCite|rfc"));

    // WHEN
    final List<CheckError> errors = analyze("A RFC 2616 b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 2, 10, List.of()));
  }

  @DisplayName("should not suggest blank interwikis")
  @Test
  void ignoreBlankInterwikis() {
    // GIVEN
    givenConfiguration(Map.of(RFC_INTERWIKIS, "|x\n "));

    // WHEN
    final List<CheckError> errors = analyze("A RFC 2616 b");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 2, 10, List.of()));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private void givenConfiguration(final Map<String, String> generalProperties) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }
}
