package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a078;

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
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm078Test {

  private static final int ALGORITHM = 78;
  private static final String TITLE = "Page";
  private static final String KEPT = "Kept reference list";
  private static final String FRWIKI_TEMPLATES =
      "références\\s*\\}\nréférences\\s*\\|(?![^}]*group)\nreflist(?![^}]*group)";

  @Autowired private CheckAlgorithm078 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report every references tag of a group except the last one")
  @Test
  void reportDuplicateReferencesTags() {
    // GIVEN
    final String text = "A<ref>a</ref>\n<references />\nB\n<references>\n</references>\nC";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int kept = text.indexOf("<references>");
    Assertions.assertThat(errors)
        .containsExactly(error(14, 29, kept, kept + "<references>\n</references>".length()));
  }

  @DisplayName("should report several duplicates, sorted, with an area limited to the tag")
  @Test
  void reportSeveralDuplicates() {
    // GIVEN
    final String text = "A <references/> B <REFERENCES/>\n<references />";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int kept = text.lastIndexOf('<');
    Assertions.assertThat(errors)
        .containsExactly(error(2, 15, kept, text.length()), error(18, 31, kept, text.length()));
  }

  @DisplayName("should group references tags by group")
  @Test
  void groupReferencesTags() {
    // GIVEN
    final String text =
        "<references group=\"n\"/>\n<references/>\n<references group=n />\n"
            + "<references group=\"\" />\n<references group=\"m\"/>\n<references group=\" n \"/>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int keptDefault = text.indexOf("<references group=\"\"");
    final int keptN = text.lastIndexOf('<');
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, 24, keptN, text.length()),
            error(24, 38, keptDefault, keptDefault + 23),
            error(38, 61, keptN, text.length()));
  }

  @DisplayName("should not report references tags separated by a ref of their group")
  @Test
  void ignoreReferencesSeparatedByRefs() {
    // GIVEN
    final List<String> texts =
        List.of(
            "A<ref>a</ref>\n<references />\nB<ref>b</ref>\n<references />",
            """
            A<ref group="nb">a</ref>
            <references group="nb"/>
            B<ref group=nb name=b />
            <references group="nb"/>""");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(errors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
  }

  @DisplayName("should report references tags with no ref of their group between them")
  @Test
  void reportReferencesWithoutRefsOfTheirGroupBetween() {
    // GIVEN
    final String text =
        """
        <references group="nb"/>
        A<ref>a</ref>
        <references group="nb"/>
        B<ref group="nb">b</ref>
        <references group="nb"/>
        <references group="nb"/>""";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("<references", 1);
    final int third = text.indexOf("<references", second + 1);
    final int fourth = text.lastIndexOf('<');
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, 25, second, second + 24), error(third, third + 25, fourth, text.length()));
  }

  @DisplayName(
      "should not report a single references tag per group, nor ignored areas or talk pages")
  @Test
  void ignoreSingleReferences() {
    // GIVEN
    final List<String> texts =
        List.of(
            "<references />",
            "<references>\n<ref name=\"a\">a</ref>\n</references>",
            "<references group=\"n\" />\n<references />",
            "<!-- <references /> -->\n<references />",
            "<nowiki><references /></nowiki>\n<references />",
            "<references />\n{{Reflist}}");

    // WHEN
    final List<List<CheckError>> errors = texts.stream().map(this::analyze).toList();
    final List<CheckError> talkErrors =
        analyze("Discussion utilisateur:" + TITLE, "<references />\n<references />");
    final List<CheckError> userErrors =
        analyze("Utilisateur:" + TITLE, "<references />\n<references />");

    // THEN
    Assertions.assertThat(errors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
    Assertions.assertThat(talkErrors).isEmpty();
    Assertions.assertThat(userErrors).hasSize(1);
  }

  @DisplayName("should count the templates of the legacy parameter in the default group")
  @Test
  void reportTemplatesFromLegacyParameter() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_078_templates_frwiki", FRWIKI_TEMPLATES));
    final String text = "<references />\n{{Références}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(0, 15, 15, text.length()));
  }

  @DisplayName(
      "should match the templates by regular expressions, from the first letter in any case")
  @Test
  void matchTemplatesByRegularExpression() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_078_templates_frwiki", FRWIKI_TEMPLATES));
    final List<String> reported =
        List.of(
            "{{reflist}}\n{{Reflist|2}}",
            "{{Références|colonnes=2}}\n<references/>",
            "{{ Références }}\n{{références}}");
    final List<String> ignored =
        List.of(
            "{{Reflist|group=n}}\n<references />",
            "{{Références|group=\"n\"}}\n<references />",
            "{{Référencesx}}\n<references />",
            "{{Notes}}\n<references />",
            "<!-- {{Reflist}} -->\n<references />");

    // WHEN
    final List<List<CheckError>> reportedErrors = reported.stream().map(this::analyze).toList();
    final List<List<CheckError>> ignoredErrors = ignored.stream().map(this::analyze).toList();

    // THEN
    Assertions.assertThat(reportedErrors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).hasSize(1));
    Assertions.assertThat(ignoredErrors)
        .allSatisfy(pageErrors -> Assertions.assertThat(pageErrors).isEmpty());
  }

  @DisplayName("should read the templates from the YAML parameters instead of the legacy ones")
  @Test
  void readTemplatesFromYaml() {
    // GIVEN
    final String yaml =
        """
        templates:
          - notes\\s*\\}
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_078_templates_frwiki", "reflist"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));

    // WHEN
    final List<CheckError> withNotes = analyze("{{Notes}}\n<references />");
    final List<CheckError> withReflist = analyze("{{Reflist}}\n<references />");

    // THEN
    Assertions.assertThat(withNotes).containsExactly(error(0, 10, 10, 24));
    Assertions.assertThat(withReflist).isEmpty();
  }

  private static CheckError error(
      final int begin, final int end, final int keptBegin, final int keptEnd) {
    return new CheckError(
        ALGORITHM,
        begin,
        end,
        CheckErrorStatus.ERROR,
        List.of(new Replacement("", false)),
        List.of(new RelatedArea(keptBegin, keptEnd, KEPT)));
  }

  private List<CheckError> analyze(final String text) {
    return analyze(TITLE, text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(title, text);
    return algorithm.analyze(analysis);
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }
}
