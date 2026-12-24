package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a544;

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
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm544Test {

  private static final int ALGORITHM = 544;
  private static final String LEGACY_PAIRS =
      """
      Début colonnes|Fin colonnes|Fin de colonnes
      col-begin|Col-end
      Début cadre
      Début boîte|Fin boîte""";
  private static final String BEGIN = "{{Début colonnes}}";
  private static final String END = "{{Fin colonnes}}";

  @Autowired private CheckAlgorithm544 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(LEGACY_PAIRS);
  }

  @DisplayName("should report an opening template without closing template")
  @Test
  void detectUnclosedTemplate() {
    // GIVEN
    final String text = "Text\n{{Début colonnes|2}}\nContent";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{Début colonnes|2}}", viewOf("Début colonnes")));
  }

  @DisplayName("should match all the closing templates and normalize the names")
  @Test
  void matchClosingTemplates() {
    // GIVEN
    final String text =
        String.join(
            "\n",
            BEGIN + " A " + END,
            "{{début colonnes}} B {{fin de colonnes}}",
            "{{Modèle:Début_colonnes}} C {{ Fin colonnes |x}}",
            "{{Col-begin}} D {{col-end}}",
            "{{Début cadre}} E",
            "{{Autre}} F",
            "<nowiki>" + BEGIN + "</nowiki>",
            "<!-- " + BEGIN + " -->");

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should close the last opened template of the pair")
  @Test
  void closeLastOpenedTemplate() {
    // GIVEN
    final String text =
        BEGIN + " first {{Début colonnes|2}} second {{Début boîte}} box " + END + " {{Fin boîte}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, BEGIN, viewOf("Début colonnes")));
  }

  @DisplayName("should close a template used both to open and to close")
  @Test
  void closeToggleTemplate() {
    // GIVEN
    givenLegacyConfiguration("Bascule|Bascule");
    final String text = "{{Bascule}} A {{Bascule}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not accept a closing template placed before or of another pair")
  @Test
  void ignorePreviousAndOtherClosingTemplates() {
    // GIVEN
    final String text = END + " " + BEGIN + " {{Fin boîte}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, BEGIN, viewOf("Début colonnes")));
  }

  @DisplayName("should suggest closing the template at the end of its center tag")
  @Test
  void closeBeforeCenterEnd() {
    // GIVEN
    final String text = "<center>\n" + BEGIN + "\nContent\n</Center>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final String error = BEGIN + "\nContent\n</Center>";
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                error,
                new Replacement(
                    BEGIN + "\nContent\n" + END + "\n</Center>",
                    "Add " + END + " before </Center>",
                    false),
                viewOf("Début colonnes")));
  }

  @DisplayName("should not add a line break before the center end tag on the same line")
  @Test
  void closeBeforeCenterEndOnSameLine() {
    // GIVEN
    final String text = "<center>" + BEGIN + " Content</center>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                BEGIN + " Content</center>",
                new Replacement(
                    BEGIN + " Content" + END + "</center>",
                    "Add " + END + " before </center>",
                    false),
                viewOf("Début colonnes")));
  }

  @DisplayName("should not use a center tag not starting just before the template")
  @Test
  void ignoreOtherCenterTags() {
    // GIVEN
    final String text =
        "<center>Title\n"
            + BEGIN
            + "</center>\n<center></center>\n"
            + BEGIN
            + "\n<center>x</center>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final ExternalView view = viewOf("Début colonnes");
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, BEGIN, view),
            new CheckError(
                ALGORITHM,
                text.lastIndexOf(BEGIN),
                text.lastIndexOf(BEGIN) + BEGIN.length(),
                List.of(view)));
  }

  @DisplayName("should not use a center tag closed inside the template")
  @Test
  void ignoreCenterTagClosedInsideTemplate() {
    // GIVEN
    final String text = "<center>{{Début colonnes|x</center>}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{Début colonnes|x</center>}}", viewOf("Début colonnes")));
  }

  @DisplayName("should report nothing without configuration")
  @Test
  void reportNothingWithoutConfiguration() {
    // GIVEN
    givenLegacyConfiguration("");

    // WHEN
    final List<CheckError> errors = analyze(BEGIN);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should use the YAML configuration instead of the legacy one")
  @Test
  void useYamlConfiguration() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(
                    "error_544_prio_frwiki", "3", "error_544_pair_templates_frwiki", LEGACY_PAIRS),
                Map.of(),
                "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        """
                        pair_templates:
                          - template: Début section
                            closing_templates: [Fin section, Fin de section]
                        """))));
    final String text = BEGIN + "{{Début section}}{{Fin de section}}{{Début section}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                text.lastIndexOf("{{Début section}}"),
                text.length(),
                List.of(viewOf("Début section"))));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
  }

  private static ExternalView viewOf(final String template) {
    return new ExternalView(
        "External Viewer", PageAnalysisTestFactory.WIKI.pageUrl("Template:" + template));
  }

  private static CheckError error(
      final String text, final String match, final Suggestion... suggestions) {
    final int begin = text.indexOf(match);
    return new CheckError(ALGORITHM, begin, begin + match.length(), List.of(suggestions));
  }

  private void givenLegacyConfiguration(final String pairs) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
            Map.of("error_544_prio_frwiki", "3", "error_544_pair_templates_frwiki", pairs),
            Map.of(),
            "frwiki"));
  }
}
