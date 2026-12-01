package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a068;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.InteractiveGlobalFix;
import org.wpcleaner.lib.check.LanguageLinkCheck;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TextInput;
import org.wpcleaner.lib.check.TextInputComparison;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm068Test {

  private static final int ALGORITHM = 68;
  private static final String EN_HOST = "en.wikipedia.org";
  private static final String DE_HOST = "de.wikipedia.org";
  private static final String PARIS_LINK = "[[:de:Paris|Ville]]";
  private static final String EIFFEL_LINK = "[[:en:Tour Eiffel]]";
  private static final String LEGACY_TEMPLATE = "error_068_template_frwiki";
  private static final String LIEN_TEMPLATE = "Lien|fr|lang=en|trad|texte|trad,lang,fr,texte";

  @Autowired private CheckAlgorithm068 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should detect links to articles of other languages")
  @Test
  void detectLanguageLinks() {
    // GIVEN
    final String withAnchor = "[[:en:Rome#History|Rome]]";
    final String withoutLanguage = "[[aen:London]]";
    final String deprecated = "[[:den:Oslo]]";
    final String text =
        String.join(
            " ",
            PARIS_LINK,
            withAnchor,
            withoutLanguage,
            deprecated,
            "[[:fr:Lyon]]",
            "[[en:Lyon]]",
            "[[:wikt:chat]]",
            "[[:ex:Nice]]",
            "[[:google:chat]]",
            "[[Lyon]]");

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, PARIS_LINK, DE_HOST, "Paris", "Ville"),
            error(text, withAnchor, EN_HOST, "Rome", "Rome"),
            error(text, withoutLanguage, EN_HOST, "London", "London"),
            error(text, deprecated, EN_HOST, "Oslo", "Oslo"));
  }

  @DisplayName("should follow the language of a prefix nested in a prefix without language")
  @Test
  void followNestedPrefixes() {
    // GIVEN
    final String spanish = "[[w:es:Madrid]]";
    final String english = "[[:w:Londres|Londres]]";
    final String text =
        String.join(" ", spanish, english, "[[w:fr:Paris|Paris]]", "[[w : Wikidata : Q90|Paris]]");

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, spanish, "es.wikipedia.org", "Madrid", "Madrid"),
            error(text, english, EN_HOST, "Londres", "Londres"));
  }

  @DisplayName("should ignore talk pages")
  @Test
  void ignoreTalkPages() {
    // WHEN
    final List<CheckError> articleErrors = analyze("Utilisateur:Lyon", PARIS_LINK);
    final List<CheckError> talkErrors = analyze("Discussion utilisateur:Lyon", PARIS_LINK);

    // THEN
    Assertions.assertThat(articleErrors)
        .containsExactly(error(PARIS_LINK, PARIS_LINK, DE_HOST, "Paris", "Ville"));
    Assertions.assertThat(talkErrors).isEmpty();
  }

  @DisplayName("should suggest templates, from the legacy configuration")
  @Test
  void suggestTemplatesWithLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(
            LEGACY_TEMPLATE,
            LIEN_TEMPLATE + "\nIll|titre|langue|original|texte\nX|a|b|c|d|e,a\nIncomplete|a|b|c"));
    final String text = PARIS_LINK + " " + EIFFEL_LINK;

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .usingRecursiveFieldByFieldElementComparator(TextInputComparison.BY_REPLACEMENT)
        .containsExactly(
            error(
                text,
                PARIS_LINK,
                DE_HOST,
                "Paris",
                "Ville",
                textInput("{{Lien}}", "{{Lien|trad=Paris|lang=de|fr=", "|texte=Ville}}", "Ville"),
                textInput(
                    "{{Ill}}", "{{Ill|titre=", "|langue=de|original=Paris|texte=Ville}}", "Ville"),
                textInput("{{X}}", "{{X|e=|a=", "|b=de|c=Paris|d=Ville}}", "Ville")),
            error(
                text,
                EIFFEL_LINK,
                EN_HOST,
                "Tour Eiffel",
                "Tour Eiffel",
                textInput(
                    "{{Lien}}",
                    "{{Lien|trad=Tour Eiffel|fr=",
                    "|texte=Tour Eiffel}}",
                    "Tour Eiffel"),
                textInput(
                    "{{Ill}}",
                    "{{Ill|titre=",
                    "|langue=en|original=Tour Eiffel|texte=Tour Eiffel}}",
                    "Tour Eiffel"),
                textInput(
                    "{{X}}", "{{X|e=|a=", "|b=en|c=Tour Eiffel|d=Tour Eiffel}}", "Tour Eiffel")));
  }

  @DisplayName("should suggest templates, from the YAML configuration replacing the legacy one")
  @Test
  void suggestTemplatesWithYamlConfiguration() {
    // GIVEN
    givenYamlConfiguration(
        """
        template:
          - template: Lien
            local_title: fr
            language: lang=de
            distant_title: trad
            text: texte
            order: [trad, lang]
          - template: Link
            local_title: fr
            language: lang=de
            distant_title: trad
            text: texte
            order:
              - trad
              - "lang, fr"
          - template: Ill
            local_title: titre
            language: langue
            distant_title: original
        """);

    final String deprecated = "[[:den:Oslo]]";
    final String text = PARIS_LINK + " " + deprecated;

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .usingRecursiveFieldByFieldElementComparator(TextInputComparison.BY_REPLACEMENT)
        .containsExactly(
            error(
                text,
                PARIS_LINK,
                DE_HOST,
                "Paris",
                "Ville",
                textInput("{{Lien}}", "{{Lien|trad=Paris|fr=", "|texte=Ville}}", "Ville"),
                textInput("{{Link}}", "{{Link|trad=Paris|fr=", "|texte=Ville}}", "Ville")),
            error(
                text,
                deprecated,
                EN_HOST,
                "Oslo",
                "Oslo",
                textInput("{{Lien}}", "{{Lien|trad=Oslo|lang=en|fr=", "|texte=Oslo}}", "Oslo"),
                textInput("{{Link}}", "{{Link|trad=Oslo|lang=en|fr=", "|texte=Oslo}}", "Oslo")));
  }

  @DisplayName("should not suggest a text with formatting or a template as the title of the page")
  @Test
  void suggestTemplatesWithoutTitleForFormattedText() {
    // GIVEN
    givenLegacyConfiguration(Map.of(LEGACY_TEMPLATE, LIEN_TEMPLATE));
    final String italic = "[[:en:Diana|''Diana'']]";
    final String template = "[[:en:Cadaval|{{11e}} duc]]";
    final String tag = "[[:en:Nice|<small>Nice</small>]]";
    final String text = String.join(" ", italic, template, tag);

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .usingRecursiveFieldByFieldElementComparator(TextInputComparison.BY_REPLACEMENT)
        .containsExactly(
            error(
                text,
                italic,
                EN_HOST,
                "Diana",
                "''Diana''",
                textInput("{{Lien}}", "{{Lien|trad=Diana|fr=", "|texte=''Diana''}}", "")),
            error(
                text,
                template,
                EN_HOST,
                "Cadaval",
                "{{11e}} duc",
                textInput("{{Lien}}", "{{Lien|trad=Cadaval|fr=", "|texte={{11e}} duc}}", "")),
            error(
                text,
                tag,
                EN_HOST,
                "Nice",
                "<small>Nice</small>",
                textInput("{{Lien}}", "{{Lien|trad=Nice|fr=", "|texte=<small>Nice</small>}}", "")));
  }

  @DisplayName("should offer to check all the language links at once")
  @Test
  void offerInteractiveGlobalFix() {
    // WHEN
    final List<InteractiveGlobalFix> fixes = algorithm.interactiveGlobalFixes();

    // THEN
    Assertions.assertThat(fixes)
        .containsExactly(new InteractiveGlobalFix("Check all language links"));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static TextInput textInput(
      final String template, final String prefix, final String suffix, final String defaultValue) {
    return new TextInput(
        "Replace using template " + template,
        "What is the title of the page on this wiki?",
        prefix,
        suffix,
        "[]{}|<>#\"",
        defaultValue);
  }

  private static CheckError error(
      final String text,
      final String link,
      final String host,
      final String title,
      final String linkText,
      final TextInput... textInputs) {
    final int begin = text.indexOf(link);
    final List<Suggestion> suggestions =
        Stream.of(
                Stream.of(
                    new LanguageLinkCheck(
                        "Check language links",
                        host,
                        title,
                        title,
                        Stream.of(linkText, title).distinct().toList())),
                Stream.of(textInputs),
                Stream.of(
                    new ExternalView(
                        "External Viewer", "https://" + host + "/wiki/" + title.replace(' ', '_'))))
            .<Suggestion>flatMap(Function.identity())
            .toList();
    return new CheckError(ALGORITHM, begin, begin + link.length(), suggestions);
  }

  private void givenLegacyConfiguration(final Map<String, String> parameters) {
    final Map<String, String> properties = new HashMap<>(parameters);
    properties.put("error_068_prio_frwiki", "3");
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private void givenYamlConfiguration(final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_068_prio_frwiki", "3", LEGACY_TEMPLATE, LIEN_TEMPLATE),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }
}
