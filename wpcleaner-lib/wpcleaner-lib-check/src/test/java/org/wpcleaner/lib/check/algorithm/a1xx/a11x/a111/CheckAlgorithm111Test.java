package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a111;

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
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm111Test {

  private static final int ALGORITHM = 111;
  private static final String TITLE = "Page";
  private static final String TEMPLATES = "error_111_templates_frwiki";
  private static final String FRWIKI_TEMPLATES =
      "Références\nNotes\nRéférences nombreuses\nPalette Succession/Magistrat romain|mr";

  @Autowired private CheckAlgorithm111 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report every reference after the last references list")
  @Test
  void reportReferencesAfterLastList() {
    // GIVEN
    final String text = "A<ref>a</ref>\n<references /><ref name=\"a\" /> B<ref>b</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("<ref name");
    final int third = text.lastIndexOf("<ref>");
    Assertions.assertThat(errors)
        .containsExactly(
            error(second, second + "<ref name=\"a\" />".length()), error(third, text.length()));
  }

  @DisplayName("should not report references followed by a list, inside a list or ignored")
  @Test
  void ignoreReferencesFollowedByList() {
    // GIVEN
    final List<String> texts =
        List.of(
            "A<ref>a</ref>",
            "A<ref>a</ref>\n<references />",
            "A<ref>a</ref>\n<references />\nB<ref>b</ref>\n<references>\n</references>",
            "A<ref name=\"a\" />\n<references>\n<ref name=\"a\">a</ref>\n</references>",
            "A<ref>a</ref>\n<references />\n<!-- <ref>b</ref> --><nowiki><ref>c</ref></nowiki>",
            "A<ref>a</ref>\n<!-- <references /> -->\nB<ref>b</ref>");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(errors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
  }

  @DisplayName("should require a later references list of the same group")
  @Test
  void checkGroups() {
    // GIVEN
    final String otherGroup = "A<ref>a</ref>\n<references />\nB<ref group=n>b</ref>";
    final List<String> laterOtherGroup =
        List.of(
            "<references />\nA<ref>a</ref>\n<references group=\"n\" />",
            "<references />\nA<ref>a</ref>\n<references group=\"n\"></references>");
    final List<String> ignored =
        List.of(
            "A<ref>a</ref>\n<references />\nB<ref group=\"n\">b</ref>\n<references group=n />",
            "A<ref>a</ref>\n<references group=\"n\" />",
            "<references />\nA<ref group=\" n \">a</ref>\n<references group=n />",
            "<references />\nA<ref group=\"\">a</ref>\n<references group=\"\" />",
            "<references />\nA<ref name=\"a\" group=\"n\" />\n<references group=n />",
            "<references />\nA<ref GROUP=n>a</ref>\n<references group=n />",
            "<references />\nA<ref group group=n>a</ref>\n<references group=n />");

    // WHEN
    final List<CheckError> otherGroupErrors = analyze(otherGroup);
    final List<List<CheckError>> laterOtherGroupErrors =
        laterOtherGroup.stream().map(this::analyze).toList();
    final List<List<CheckError>> ignoredErrors = ignored.stream().map(this::analyze).toList();

    // THEN
    final int reference = otherGroup.indexOf("<ref group");
    Assertions.assertThat(otherGroupErrors).containsExactly(error(reference, otherGroup.length()));
    Assertions.assertThat(laterOtherGroupErrors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).containsExactly(error(16, 28)));
    Assertions.assertThat(ignoredErrors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
  }

  @DisplayName("should count the templates of the legacy parameter as references lists")
  @Test
  void countTemplatesFromLegacyParameter() {
    // GIVEN
    givenLegacyConfiguration(Map.of(TEMPLATES, FRWIKI_TEMPLATES));
    final String templateOnly = "A<ref>a</ref>\n{{Références}}\nB<ref>b</ref>";
    final List<String> ignored =
        List.of(
            "A<ref>a</ref>\n<references />\nB<ref>b</ref>\n{{Références}}",
            "A<ref>a</ref>\n<references />\nB<ref>b</ref>\n{{références|colonnes=2}}",
            "A<ref>a</ref>\n<references />\nB<ref group=n>b</ref>\n{{Notes}}",
            "<references />\nA<ref group=mr>a</ref>\n{{Palette Succession/Magistrat romain}}");
    final List<String> reported =
        List.of(
            "A<ref>a</ref>\n<references />\nB<ref>b</ref>\n{{Référencesx}}",
            "A<ref>a</ref>\n<references />\nB<ref>b</ref>\n<!-- {{Références}} -->",
            "<references />\nA<ref>a</ref>\n{{Palette Succession/Magistrat romain}}");

    // WHEN
    final List<CheckError> templateOnlyErrors = analyze(templateOnly);
    final List<List<CheckError>> ignoredErrors = ignored.stream().map(this::analyze).toList();
    final List<List<CheckError>> reportedErrors = reported.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(templateOnlyErrors)
        .containsExactly(error(templateOnly.lastIndexOf("<ref>"), templateOnly.length()));
    Assertions.assertThat(ignoredErrors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
    Assertions.assertThat(reportedErrors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).hasSize(1));
  }

  @DisplayName("should read the references_templates parameter only without templates")
  @Test
  void readReferencesTemplatesParameter() {
    // GIVEN
    final String text = "<references />\nA<ref>a</ref>\n{{Notes}}";

    // WHEN
    givenLegacyConfiguration(Map.of("error_111_references_templates_frwiki", "Notes"));
    final List<CheckError> fallbackErrors = analyze(text);
    givenLegacyConfiguration(
        Map.of("error_111_references_templates_frwiki", "Notes", TEMPLATES, "Reflist"));
    final List<CheckError> templatesErrors = analyze(text);

    // THEN
    Assertions.assertThat(fallbackErrors).isEmpty();
    Assertions.assertThat(templatesErrors).hasSize(1);
  }

  @DisplayName("should read the templates from the YAML parameters instead of the legacy ones")
  @Test
  void readTemplatesFromYaml() {
    // GIVEN
    final String yaml =
        """
        templates:
          - template: Notes
          - template: Palette Succession/Magistrat romain
            group: mr
          - template: " Reflist "
            group: " n "
          - template: Refs
            group: ""
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of(TEMPLATES, "Références"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));

    // WHEN
    final List<CheckError> withNotes = analyze("<references />\nA<ref>a</ref>\n{{Notes}}");
    final List<CheckError> withReferences =
        analyze("<references />\nA<ref>a</ref>\n{{Références}}");
    final List<CheckError> withGroup =
        analyze("<references />\nA<ref group=mr>a</ref>\n{{Palette Succession/Magistrat romain}}");
    final List<CheckError> withoutGroup =
        analyze("<references />\nA<ref>a</ref>\n{{Palette Succession/Magistrat romain}}");
    final List<CheckError> withSpaces =
        analyze("<references />\nA<ref group=n>a</ref>\n{{Reflist}}");
    final List<CheckError> withEmptyGroup =
        analyze("<references />\nA<ref group=n>a</ref>\n{{Refs}}");

    // THEN
    Assertions.assertThat(withNotes).isEmpty();
    Assertions.assertThat(withReferences).containsExactly(error(16, 28));
    Assertions.assertThat(withGroup).isEmpty();
    Assertions.assertThat(withoutGroup).containsExactly(error(16, 28));
    Assertions.assertThat(withSpaces).isEmpty();
    Assertions.assertThat(withEmptyGroup).isEmpty();
  }

  private static CheckError error(final int begin, final int end) {
    return new CheckError(ALGORITHM, begin, end, List.of());
  }

  private List<CheckError> analyze(final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(TITLE, text);
    return algorithm.analyze(analysis);
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }
}
