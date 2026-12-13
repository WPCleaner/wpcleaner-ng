package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a046;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm046Test {

  private static final int ALGORITHM = 46;
  private static final String ARTICLE = "Paris";

  @Autowired private CheckAlgorithm046 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should not report correctly opened elements")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a [[b]] c",
        "a [[b|c]] d",
        "a [[b|[c]]] d",
        "a [[File:b.jpg|thumb|c]] d",
        "a [[File:b.jpg|thumb|[c]]] d",
        "a [[Category:B]] c",
        "a [[de:B]] c",
        "a [[wikt:b]] c",
        "a [[{{b}}]] c",
        "a [[{{{b}}}]] c",
        "a [[{{#if:b|c}}]] d",
        "a [[Festival {{CURRENTYEAR}}]] b",
        "a [[b {{#time:Y}} c]] d",
        "a [[b#c {1}|d]] e",
        "a [[b<!-- c -->]] d",
        "a [[b|c<br>d]] e",
        "a [[http://example.org b]] c",
      })
  void correctElements(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore brackets in areas without wiki syntax")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a <!-- b]] --> c",
        "a <nowiki>b]]</nowiki> c",
        "a <code>b]]</code> c",
        "a <pre>b]]</pre> c",
        "a <math>b]]</math> c",
        "a <syntaxhighlight lang=\"text\">b]]</syntaxhighlight> c",
        "a <span title=\"b]]\">c</span> d",
      })
  void ignoredAreas(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should suggest deleting brackets without an opening on the line")
  @Test
  void deletion() {
    // GIVEN
    final String text = "a [b\nc]] d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "]]", deletion(false)));
  }

  @DisplayName("should stop the search for an opening at closing brackets")
  @ParameterizedTest
  @ValueSource(strings = {"[a] b]] c", "{{a}} b]] c"})
  void searchStoppedByClosingBrackets(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "]]", deletion(false)));
  }

  @DisplayName("should automatically delete extra brackets after a link or a category")
  @ParameterizedTest
  @ValueSource(strings = {"a [[b]]]] c", "a [[Category:B]]]]\n"})
  void deletionAfterLink(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.lastIndexOf("]]");
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, begin, begin + 2, deletion(true)));
  }

  @DisplayName("should not automatically delete extra brackets after an image")
  @Test
  void deletionAfterImage() {
    // GIVEN
    final String text = "a [[File:b.jpg]]]] c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.lastIndexOf("]]");
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, begin, begin + 2, deletion(false)));
  }

  @DisplayName("should not automatically delete extra brackets after unmatched opening brackets")
  @ParameterizedTest
  @ValueSource(strings = {"[[a\n[[b]]]] c", "[[a [[b]]]] c"})
  void deletionAfterUnmatchedOpening(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.lastIndexOf("]]");
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, begin, begin + 2, deletion(false)));
  }

  @DisplayName("should ignore unmatched opening brackets in areas without wiki syntax")
  @Test
  void deletionAfterIgnoredOpening() {
    // GIVEN
    final String text = "<!-- [[a -->\n[[b]]]] c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.lastIndexOf("]]");
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, begin, begin + 2, deletion(true)));
  }

  @DisplayName("should automatically delete brackets at the end of a gallery line")
  @Test
  void deletionInGallery() {
    // GIVEN
    final String text = "<gallery>\nFile:a.jpg|b]]\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "]]", deletion(true)));
  }

  @DisplayName("should not automatically delete brackets inside a gallery line")
  @Test
  void deletionInsideGalleryLine() {
    // GIVEN
    final String text = "<gallery>\nFile:a.jpg|b]] c\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "]]", deletion(false)));
  }

  @DisplayName("should not automatically delete brackets outside the main namespace")
  @Test
  void deletionOutsideMainNamespace() {
    // GIVEN
    final String text = "a [[b]]]] c";

    // WHEN
    final List<CheckError> errors = analyze("User:Paris", text);

    // THEN
    final int begin = text.lastIndexOf("]]");
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, begin, begin + 2, deletion(false)));
  }

  @DisplayName("should suggest an internal link for a single opening bracket")
  @Test
  void singleSquareBracket() {
    // GIVEN
    final String text = "a [b|c]] d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "[b|c]]", List.of(new Replacement("[[b|c]]", false))));
  }

  @DisplayName("should limit the search for an opening to the enclosing reference")
  @Test
  void enclosingReference() {
    // GIVEN
    final String text = "a [b <ref>c]]</ref> d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text, deletion(false)));
  }

  @DisplayName("should not limit the search for an opening to references outside the brackets")
  @Test
  void referencesOutside() {
    // GIVEN
    final String text = "a [b <ref>c</ref> d]] e";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[b <ref>c</ref> d]]",
                List.of(new Replacement("[[b <ref>c</ref> d]]", false))));
  }

  @DisplayName("should suggest deleting the end of a link with a template in its target")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Lee Enfield {{n°|4}}|a]]",
        "[[{{1er|régiment}} b]]",
        "[[C{{{1}}}]]",
        "[[w:Lee Enfield {{n°|4}}|a]]",
        "[[Festival{{|32e| festival}} du film]]"
      })
  void deletionAfterTemplateInLinkTarget(final String link) {
    // GIVEN
    final String text = "a " + link + " d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text, deletion(false)));
  }

  @DisplayName("should suggest a pipe for a curly bracket in a link title")
  @ParameterizedTest
  @ValueSource(strings = {"[[hébreu{hébraïque]]", "[[hébreu}hébraïque]]"})
  void pipeForCurlyBracket(final String link) {
    // GIVEN
    final String text = "a " + link + " b";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, link, List.of(new Replacement("[[hébreu|hébraïque]]", false))));
  }

  @DisplayName("should suggest an internal link or a template for curly opening brackets")
  @ParameterizedTest
  @ValueSource(strings = {"{{b|c]]", "{b|c]]"})
  void curlyBrackets(final String found) {
    // GIVEN
    final String text = "a " + found + " d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                found,
                List.of(new Replacement("[[b|c]]", false), new Replacement("{{b|c}}", false))));
  }

  @DisplayName("should automatically remove a bracket after an external link")
  @Test
  void externalLink() {
    // GIVEN
    final String text = "a [[b]] [http://example.org c]] d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text, externalLinkEnd(true)));
  }

  @DisplayName("should not automatically remove a bracket after an external link with a bracket")
  @Test
  void externalLinkWithBracket() {
    // GIVEN
    final String text = "a [http://example.org c[d]] e";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text, externalLinkEnd(false)));
  }

  @DisplayName("should not automatically remove a bracket after an external link after a bracket")
  @Test
  void externalLinkAfterBracket() {
    // GIVEN
    final String text = "a [b [http://example.org c]] d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text, externalLinkEnd(false)));
  }

  @DisplayName("should automatically remove a bracket after an external link after a line break")
  @Test
  void externalLinkAfterLineBreak() {
    // GIVEN
    final String text = "a [b\n[http://example.org c]] d";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text, externalLinkEnd(true)));
  }

  @DisplayName("should not automatically remove a bracket after an external link outside articles")
  @Test
  void externalLinkOutsideMainNamespace() {
    // GIVEN
    final String text = "a [http://example.org c]] d";

    // WHEN
    final List<CheckError> errors = analyze("User:Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(closingError(text, externalLinkEnd(false)));
  }

  @DisplayName("should report as false positives links with only title templates in their target")
  @Test
  void reportTitleTemplatesAsFalsePositives() {
    // GIVEN
    givenConfiguration(Map.of("error_046_templates_frwiki", "Wikidata"));
    final String interwiki = "[[commons:Category:{{Wikidata|1=P373}}]]";
    final String internal = "[[A {{wikidata|P1}}|b]]";
    final String other = "[[w:Lee Enfield {{n°|4}}|a]]";
    final String mixed = "[[w:C {{Wikidata|P2}} {{n°|4}}]]";
    final String text = String.join(" ", interwiki, internal, other, mixed);

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            titleTemplateFalsePositive(text, interwiki, "{{Wikidata|1=P373}}"),
            titleTemplateFalsePositive(text, internal, "{{wikidata|P1}}"),
            closingAt(text, other),
            closingAt(text, mixed));
  }

  private static CheckError closingAt(final String text, final String link) {
    final int begin = text.indexOf(link) + link.length() - 2;
    return new CheckError(ALGORITHM, begin, begin + 2, deletion(false));
  }

  private static CheckError titleTemplateFalsePositive(
      final String text, final String link, final String template) {
    final int linkBegin = text.indexOf(link);
    final int templateBegin = text.indexOf(template);
    final int begin = linkBegin + link.length() - 2;
    return new CheckError(
        ALGORITHM,
        begin,
        begin + 2,
        CheckErrorStatus.FALSE_POSITIVE,
        List.of(),
        List.of(
            new RelatedArea(
                templateBegin, templateBegin + template.length(), "Template producing a title")));
  }

  private void givenConfiguration(final Map<String, String> checkWikiProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(checkWikiProperties, Map.of(), "frwiki"));
  }

  private List<CheckError> analyze(final String text) {
    return analyze(ARTICLE, text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static List<Replacement> deletion(final boolean automatic) {
    return List.of(new Replacement("", automatic));
  }

  private static List<Replacement> externalLinkEnd(final boolean automatic) {
    return List.of(new Replacement("]", automatic));
  }

  private static CheckError closingError(final String text, final List<Replacement> replacements) {
    final int begin = text.lastIndexOf("]]");
    return new CheckError(ALGORITHM, begin, begin + 2, replacements);
  }

  private static CheckError error(
      final String text, final String found, final List<Replacement> replacements) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), replacements);
  }
}
