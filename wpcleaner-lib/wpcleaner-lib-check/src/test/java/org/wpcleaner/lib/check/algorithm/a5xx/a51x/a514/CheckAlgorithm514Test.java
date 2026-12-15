package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a514;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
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
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm514Test {

  private static final int ALGORITHM = 514;
  private static final String REF_BY_TEMPLATE = "error_514_ref_by_template_frwiki";
  private static final String CASSINI_USAGE = "<ref name=\"Cassini\" />";
  private static final String CASSINI_TEMPLATE = "{{Population de France/tableau}}";

  @Autowired private CheckAlgorithm514 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
    givenGeneralConfiguration("Références|groupe,group", "");
  }

  @DisplayName("should report a named reference whose content is defined nowhere")
  @Test
  void reportMissingNamedReference() {
    // GIVEN
    final String usage = "<ref name=\"b\" />";
    final String text = "Texte<ref name=\"a\">Livre</ref> suite" + usage + ".";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, usage, List.of(new Replacement("<ref name=\"a\" />", false))));
  }

  @DisplayName("should report named references with an empty content")
  @Test
  void reportEmptyContent() {
    // GIVEN
    final String empty = "<ref name=\"a\"></ref>";
    final String blank = "<ref name=\"b\">  </ref>";
    final String text = "Texte" + empty + " suite" + blank + ".";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, empty, List.of()), error(text, blank, List.of()));
  }

  @DisplayName("should not report named references defined before or after their use")
  @Test
  void ignoreDefinedReferences() {
    // GIVEN
    final String text =
        "Texte<ref name=\"a\" /> suite<ref name=\" a \">Livre</ref>"
            + "<ref name=\"a\"></ref> fin<ref name=a/>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore unnamed, unclosed and commented references")
  @Test
  void ignoreOtherReferences() {
    // GIVEN
    final String text =
        "Texte<ref /> suite<ref></ref><!-- <ref name=\"a\" /> --><nowiki><ref name=\"b\"/></nowiki>"
            + "<ref name=\"c\">Livre";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should match names in the group of the reference")
  @Test
  void matchGroups() {
    // GIVEN
    final String otherGroup = "<ref name=\"a\" />";
    final String text =
        "Texte<ref group=\"n\" name=\"a\">Note</ref> suite<ref group=\"n\" name=\"a\" />"
            + otherGroup;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                otherGroup,
                List.of(new Replacement("<ref group=\"n\" name=\"a\" />", false))));
  }

  @DisplayName("should accept references defined in a references list of the same group")
  @Test
  void acceptListDefinedReferences() {
    // GIVEN
    final String text =
        "Texte<ref group=\"n\" name=\"a\" /> suite<ref group=\"g\" name=\"b\" />"
            + "<references group=\"n\"><ref name=\"a\">Note</ref></references>"
            + "{{Références|groupe=g|refs=<ref name=\"b\">Livre</ref>}}";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should suggest defined names sorted by group and name, limited to 40")
  @Test
  void limitSuggestions() {
    // GIVEN
    final String definitions =
        IntStream.range(10, 50)
            .mapToObj("<ref name=\"r%d\">Livre</ref>"::formatted)
            .reduce("", String::concat);
    final String usage = "<ref name=\"x\" />";
    final String text = "Texte" + usage + definitions;
    final String moreText = text + "<ref group=\"n\" name=\"a\">Note</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);
    final List<CheckError> moreErrors = analyze("Paris", moreText);

    // THEN
    final List<Suggestion> replacements =
        IntStream.range(10, 50)
            .<Suggestion>mapToObj(
                number -> new Replacement("<ref name=\"r%d\" />".formatted(number), false))
            .toList();
    Assertions.assertThat(errors).containsExactly(error(text, usage, replacements));
    Assertions.assertThat(moreErrors)
        .containsExactly(
            error(
                moreText,
                usage,
                Stream.concat(replacements.stream(), Stream.of(new Information("..."))).toList()));
  }

  @DisplayName("should accept names defined by templates present in the page")
  @Test
  void acceptNamesDefinedByTemplates() {
    // GIVEN
    givenConfiguration(Map.of(REF_BY_TEMPLATE, "Population de France/tableau|Insee|Cassini"));
    final String inGroup = "<ref group=\"n\" name=\"Cassini\" />";
    final String text =
        "Texte" + CASSINI_USAGE + inGroup + "<ref name=\"Insee\"/>" + CASSINI_TEMPLATE;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);
    final List<CheckError> withoutTemplate = analyze("Paris", "Texte" + CASSINI_USAGE);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, inGroup, List.of()));
    Assertions.assertThat(withoutTemplate).hasSize(1);
  }

  @DisplayName(
      "should read the names defined by templates from YAML, replacing the legacy property")
  @Test
  void readNamesDefinedByTemplatesFromYaml() {
    // GIVEN
    givenYamlConfiguration(
        Map.of(REF_BY_TEMPLATE, "Population de France/tableau|Insee"),
        """
        ref_by_template:
          - template: Population de France/tableau
            parameters: [Cassini]
        """);
    final String insee = "<ref name=\"Insee\" />";
    final String text = "Texte" + CASSINI_USAGE + insee + CASSINI_TEMPLATE;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, insee, List.of()));
  }

  @DisplayName("should accept names defined by templates of a group")
  @Test
  void acceptNamesDefinedByTemplateGroups() {
    // GIVEN
    givenGeneralConfiguration(
        "Références|groupe,group", "Démographie|Population de France/tableau");
    givenYamlConfiguration(
        Map.of(REF_BY_TEMPLATE, "Autre|Insee"),
        """
        ref_by_template:
          - group: Démographie
            parameters: [Cassini]
        """);

    // WHEN
    final List<CheckError> errors = analyze("Paris", "Texte" + CASSINI_USAGE + CASSINI_TEMPLATE);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError error(
      final String text, final String reference, final List<? extends Suggestion> suggestions) {
    final int begin = text.indexOf(reference);
    return new CheckError(ALGORITHM, begin, begin + reference.length(), suggestions);
  }

  private void givenConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private void givenYamlConfiguration(final Map<String, String> properties, final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(properties, Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }

  private void givenGeneralConfiguration(
      final String referencesTemplates, final String templateGroups) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(
            Map.of(
                "general_references_templates",
                referencesTemplates,
                "general_template_groups",
                templateGroups),
            Map.of()));
  }
}
