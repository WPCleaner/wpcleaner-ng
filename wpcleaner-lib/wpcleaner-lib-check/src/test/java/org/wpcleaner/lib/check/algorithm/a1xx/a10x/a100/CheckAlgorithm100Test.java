package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a100;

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
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm100Test {

  private static final int ALGORITHM = 100;

  @Autowired private CheckAlgorithm100 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void resetConfiguration() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should report unclosed <ul> and <ol> tags, suggesting their removal")
  @Test
  void reportUnclosedListStartTags() {
    // GIVEN
    final String text = "<ul><li>a</li> <ol><li>b</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(removal(text, "<ul>"), removal(text, "<ol>"));
  }

  @DisplayName("should report unclosed <ul> and <ol> tags inside a list")
  @Test
  void reportUnclosedListInsideList() {
    // GIVEN
    final String text = "<ul><li>a</li><ol></ul>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(removal(text, "<ol>"));
  }

  @DisplayName(
      "should report </ul>, </ol> and </li> tags without start tag, suggesting their removal")
  @Test
  void reportUnmatchedEndTags() {
    // GIVEN
    final String text = "a</ul> b</OL> c</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(removal(text, "</ul>"), removal(text, "</OL>"), removal(text, "</li>"));
  }

  @DisplayName("should not report complete list tags, whatever the case")
  @Test
  void ignoreCompleteTags() {
    // GIVEN
    final String text = "<ul><li>a</li><LI>b</li></UL> <ol >\n<li>c</li>\n</ol>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report <li> tags without match inside a list, their end tag is optional")
  @Test
  void ignoreItemsInsideList() {
    // GIVEN
    final String text = "<ul><li>a<li>b</li></li></ul> <ol>\n<li>c\n<li/>\n</ol>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName(
      "should not report <li> tags starting a wikitext list item, MediaWiki puts them in the list")
  @Test
  void ignoreItemsStartingWikitextListItem() {
    // GIVEN
    final String text = "#a\n#<li value=\"29\">b\n#c\n*<li value=3>d\n** \t<LI>e\n# <li>f</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName(
      "should report <li> tags after other text or in definition lists, even on a list item line")
  @Test
  void reportItemsNotStartingWikitextListItem() {
    // GIVEN
    final String text = ":<li>a\n;<li>b\n#c <li>d";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(removal(text, "<li>a"), removal(text, "<li>b"), removal(text, "<li>d"));
  }

  @DisplayName(
      "should report </li> after a template starting a list item as a false positive, with the template")
  @Test
  void reportItemsStartedByTemplatesAsFalsePositives() {
    // GIVEN
    givenConfiguration(Map.of("error_100_templates_frwiki", "Numérotation"));
    final String text = "#a\n# {{numérotation|7}}''b''</li> \n#c";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(falsePositive(text, "{{numérotation|7}}"));
  }

  @DisplayName("should accept templates starting a list item from the YAML configuration only")
  @Test
  void startItemsWithYamlTemplates() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_100_prio_frwiki", "1", "error_100_templates_frwiki", "Autre"),
                Map.of(),
                "frwiki")
            .withParameters(
                Map.of(ALGORITHM, CheckAlgorithmParameters.parse("templates:\n  - Numérotation"))));
    final String text = "#{{Numérotation|7}}a</li>\n#{{Autre}}b</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            falsePositive(text, "{{Numérotation|7}}"),
            removal(text, "</li>", text.lastIndexOf("</li>")));
  }

  @DisplayName(
      "should report </li> after a configured template on a previous line, after a list tag or without template")
  @Test
  void reportEndTagsNotClosingTemplateItems() {
    // GIVEN
    givenConfiguration(Map.of("error_100_templates_frwiki", "Numérotation"));
    final String text =
        "#{{Numérotation|7}}a\nb</li>\n#{{Numérotation|8}}c</ul>d</li>\n#{{Autre}}e</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            removal(text, "</li>\n#{{Numérotation|8}}"),
            removal(text, "</ul>"),
            removal(text, "</li>\n#{{Autre}}"),
            removal(text, "</li>", text.lastIndexOf("</li>")));
  }

  @DisplayName("should report self closing list tags, except items inside a list")
  @Test
  void reportSelfClosingTags() {
    // GIVEN
    final String text = "a <ul/> b <ol /> c <li/> <ul><li/></ul>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(removal(text, "<ul/>"), removal(text, "<ol />"), removal(text, "<li/>"));
  }

  @DisplayName(
      "should close automatically an item at the end of its line when the next line starts with a list tag")
  @Test
  void closeItemAtEndOfLine() {
    // GIVEN
    final String text = "<li>a</li>\n  <LI>b\n<li>c</li>\nd";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "<LI>b", new Replacement("<LI>b</LI>", true)));
  }

  @DisplayName("should not close an item when the next line doesn't start with a list tag")
  @Test
  void keepItemFollowedByText() {
    // GIVEN
    final String text = "<li>a\nb <li>c</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(removal(text, "<li>"));
  }

  @DisplayName("should not close an item on the last line")
  @Test
  void keepItemOnLastLine() {
    // GIVEN
    final String text = "<ol>a\n<li>b";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(removal(text, "<ol>"), removal(text, "<li>"));
  }

  @DisplayName("should not close an item not at the start of its line")
  @Test
  void keepItemAfterText() {
    // GIVEN
    final String text = "a <li>b\n<li>c</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(removal(text, "<li>"));
  }

  @DisplayName("should not close an item followed by another list tag on the same line")
  @Test
  void keepItemFollowedByListTagOnSameLine() {
    // GIVEN
    final String text = "<li>a <li>b\n<li>c</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(removal(text, "<li>"), removal(text, "<li>b"));
  }

  @DisplayName("should close only unclosed <li> start tags at the end of their line")
  @Test
  void closeOnlyItemStartTags() {
    // GIVEN
    final String text = "<ul>\n<li>a</li>\nb\n</li>\n<li>c</li>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(removal(text, "<ul>"), removal(text, "</li>\n<li>c"));
  }

  @DisplayName("should report tags in all namespaces, including talk namespaces")
  @Test
  void reportInAllNamespaces() {
    // GIVEN
    final String text = "a <ul>b";

    // WHEN
    final List<CheckError> templateErrors = analyze("Modèle:Paris", text);
    final List<CheckError> talkErrors = analyze("Discussion utilisateur:Paris", text);

    // THEN
    Assertions.assertThat(templateErrors).hasSize(1);
    Assertions.assertThat(talkErrors).hasSize(1);
  }

  @DisplayName("should not report other tags, or list tags in comments and non wiki content")
  @Test
  void ignoreOtherTags() {
    // GIVEN
    final String text =
        "<span>a <!-- <ul> --> <nowiki><li></nowiki> <syntaxhighlight lang=\"x\"></ol></syntaxhighlight>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError removal(final String text, final String found) {
    final int begin = text.indexOf(found);
    final int end = text.indexOf('>', begin) + 1;
    return new CheckError(ALGORITHM, begin, end, List.of(new Replacement("", false)));
  }

  private void givenConfiguration(final Map<String, String> checkWikiProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(checkWikiProperties, Map.of(), "frwiki"));
  }

  private static CheckError removal(final String text, final String found, final int begin) {
    final int end = text.indexOf(found, begin) + found.length();
    return new CheckError(ALGORITHM, begin, end, List.of(new Replacement("", false)));
  }

  private static CheckError falsePositive(final String text, final String template) {
    final int templateBegin = text.indexOf(template);
    final int begin = text.indexOf("</li>", templateBegin);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + "</li>".length(),
        CheckErrorStatus.FALSE_POSITIVE,
        List.of(),
        List.of(
            new RelatedArea(templateBegin, templateBegin + template.length(), "List item start")));
  }

  private static CheckError error(
      final String text, final String found, final Replacement replacement) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of(replacement));
  }
}
