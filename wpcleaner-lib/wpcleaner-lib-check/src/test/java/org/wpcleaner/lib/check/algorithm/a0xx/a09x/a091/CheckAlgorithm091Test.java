package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a091;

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
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.repository.interwiki.InterwikiRepository;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.LanguageLinkCheck;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TextInput;
import org.wpcleaner.lib.check.TextInputComparison;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm091Test {

  private static final int ALGORITHM = 91;
  private static final String EN_URL = "https://en.wikipedia.org/wiki/";
  private static final String WIKTIONARY_URL = "https://fr.wiktionary.org/wiki/chat";
  private static final String WIKTIONARY_LINK = "[" + WIKTIONARY_URL + " chat]";
  private static final String GOOGLE_URL = "https://www.google.com/search?q=chat&hl=fr";
  private static final String GOOGLE_LINK = "[" + GOOGLE_URL + " chat]";
  private static final String LIEN_TEMPLATE = "Lien|fr|lang=en|trad|texte|trad,lang,fr,texte";

  @Autowired private CheckAlgorithm091 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private InterwikiRepository interwikiRepository;

  @BeforeEach
  void setUp() {
    PageAnalysisTestFactory.addInterwikis(interwikiRepository);
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should fix manually links to articles of other languages")
  @Test
  void fixLanguageLinks() {
    // GIVEN
    final String withText = "[" + EN_URL + "Tour_Eiffel Eiffel tower]";
    final String bare = "https://de.wikipedia.org/wiki/Paris";
    final String doubled = "[[" + EN_URL + "London London]]";
    final String fragment = "[" + EN_URL + "Rome#History Rome]";
    final String attributes = "[" + EN_URL + "Oslo?oldid=1 Oslo]";
    final String mobile = "[https://en.m.wikipedia.org/wiki/Nantes Nantes]";
    final String protocolRelative = "[//en.wikipedia.org/wiki/Nice Nice]";
    final String text =
        String.join(
            " ",
            withText,
            bare,
            doubled,
            fragment,
            attributes,
            mobile,
            protocolRelative,
            "[https://en.x.wikipedia.org/wiki/Nice Nice]",
            "[https://m.en.wikipedia.org/wiki/Nice Nice]",
            "[https://en.wikipedia.org/w/index.php?title=Nice Nice]",
            "[https://fr.wikipedia.org/wiki/Lyon Lyon]",
            WIKTIONARY_LINK,
            GOOGLE_LINK);

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                withText,
                "[[:en:Tour Eiffel|Eiffel tower]]",
                check("en", "Tour Eiffel", "Eiffel tower"),
                false,
                EN_URL + "Tour_Eiffel"),
            error(text, bare, "[[:de:Paris|Paris]]", check("de", "Paris", "Paris"), false, bare),
            error(
                text,
                doubled,
                "[[:en:London|London]]",
                check("en", "London", "London"),
                false,
                EN_URL + "London"),
            error(
                text,
                fragment,
                "[[:en:Rome#History|Rome]]",
                check("en", "Rome", "Rome"),
                false,
                EN_URL + "Rome#History"),
            error(
                text,
                attributes,
                "[[:en:Oslo|Oslo]]",
                check("en", "Oslo", "Oslo"),
                false,
                EN_URL + "Oslo?oldid=1"),
            error(
                text,
                mobile,
                "[[:en:Nantes|Nantes]]",
                check("en", "Nantes", "Nantes"),
                false,
                "https://en.m.wikipedia.org/wiki/Nantes"),
            error(
                text,
                protocolRelative,
                "[[:en:Nice|Nice]]",
                check("en", "Nice", "Nice"),
                false,
                "https://en.wikipedia.org/wiki/Nice"));
  }

  @DisplayName("should fix manually links to articles of other languages followed by a pipe")
  @Test
  void fixLanguageLinksWithPipe() {
    // GIVEN
    final String simple = "[" + EN_URL + "Tour_Eiffel|Eiffel tower]";
    final String doubled = "[[https://de.wikipedia.org/wiki/Paris#Geschichte|Paris]]";
    final String text =
        String.join(
            " ",
            simple,
            doubled,
            "[" + EN_URL + "Oslo?oldid=1|Oslo]",
            "[https://fr.wiktionary.org/wiki/chat|chat]",
            "[https://example.org/a|Ex]");

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                simple,
                "[[:en:Tour Eiffel|Eiffel tower]]",
                check("en", "Tour Eiffel", "Eiffel tower"),
                false,
                EN_URL + "Tour_Eiffel"),
            error(
                text,
                doubled,
                "[[:de:Paris#Geschichte|Paris]]",
                check("de", "Paris", "Paris"),
                false,
                "https://de.wikipedia.org/wiki/Paris#Geschichte"));
  }

  @DisplayName("should fix manually links to articles of other languages in timelines")
  @Test
  void fixTimelineLanguageLinks() {
    // GIVEN
    final String withText = "[" + EN_URL + "Hubble_Space_Telescope|Hubble]";
    final String attribute = "link:" + EN_URL + "Hubble";
    final String withAttributes = "[" + EN_URL + "Hubble?action=edit|Edit]";
    final String text =
        "<timeline>\n  bar:A text:\""
            + withText
            + "\"\n  bar:B text:Hubble "
            + attribute
            + "\n  bar:C text:\""
            + withAttributes
            + " [https://example.org/|Ex]\"\n</timeline>";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            timelineError(
                text,
                withText,
                EN_URL + "Hubble_Space_Telescope",
                new Replacement("[[:en:Hubble Space Telescope|Hubble]]", false)),
            timelineError(text, attribute, EN_URL + "Hubble"),
            timelineError(text, withAttributes, EN_URL + "Hubble?action=edit"));
  }

  @DisplayName(
      "should fix manually free links to articles of other languages followed by a brace or a pipe")
  @Test
  void fixLanguageLinksWithInvalidTitle() {
    // GIVEN
    final String braced = "https://de.wikipedia.org/wiki/Georg-Cantor-Medaille";
    final String piped = EN_URL + "Bhay:_X";
    final String text =
        "<ref>{"
            + braced
            + "}</ref> ''["
            + piped
            + "|[[:en:Bhay:_X|Bhay]] https://fr.wiktionary.org/wiki/chat}";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                braced,
                "[[:de:Georg-Cantor-Medaille|Georg-Cantor-Medaille]]",
                check("de", "Georg-Cantor-Medaille", "Georg-Cantor-Medaille"),
                false,
                braced),
            error(
                text,
                piped,
                "[[:en:Bhay: X|Bhay: X]]",
                check("en", "Bhay: X", "Bhay: X"),
                false,
                piped));
  }

  @DisplayName("should fix manually image links to pages of other languages")
  @Test
  void fixImageLinks() {
    // GIVEN
    final String sameImage = "https://de.wikipedia.org/wiki/Datei:Vitosha_boulevard.jpg";
    final String article = "https://de.wikipedia.org/wiki/Neapel#Metro";
    final String attributes = EN_URL + "Oslo?oldid=1";
    final String text =
        "[[Fichier:Naples.jpg|vignette|lien="
            + article
            + "|A]] <gallery>\nVitosha_boulevard.jpg|lien="
            + sameImage
            + "|B\n</gallery> [[Fichier:C.jpg|lien="
            + attributes
            + "]] [[Fichier:D.jpg|lien=https://fr.wikipedia.org/wiki/Paris]] [[Fichier:E.jpg|lien=Paris]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            imageError(text, article, new Replacement("|lien=:de:Neapel#Metro", false)),
            imageError(text, sameImage, new Replacement("", false)),
            imageError(text, attributes));
  }

  @DisplayName("should report only articles, not talk pages")
  @Test
  void ignoreTalkPages() {
    // GIVEN
    final String link = "[" + EN_URL + "Paris Paris]";

    // WHEN
    final List<CheckError> talkErrors = analyze("Discussion utilisateur:Lyon", link);
    final List<CheckError> userErrors = analyze("Utilisateur:Lyon", link);

    // THEN
    Assertions.assertThat(talkErrors).isEmpty();
    Assertions.assertThat(userErrors)
        .containsExactly(
            error(
                link,
                link,
                "[[:en:Paris|Paris]]",
                check("en", "Paris", "Paris"),
                false,
                EN_URL + "Paris"));
  }

  @DisplayName("should report links to wikis without language when only_language is false")
  @Test
  void reportOtherWikisWithLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(
            "error_091_only_language_frwiki",
            "false",
            "error_091_link_templates_frwiki",
            "Lien web|url|titre"));
    final String bare = "https://fr.wiktionary.org/wiki/chien";
    final String withoutText = "[https://fr.wiktionary.org/wiki/rat]";
    final String template = "{{Lien web|url=https://fr.wiktionary.org/wiki/loup|titre=Loup}}";
    final String english = "[" + EN_URL + "Paris Paris]";
    final String text =
        String.join(
            " ",
            WIKTIONARY_LINK,
            bare,
            withoutText,
            template,
            english,
            GOOGLE_LINK,
            "[https://example.org/ home]",
            "[https://example.m.org/wiki/Home home]");

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, WIKTIONARY_LINK, "[[:wikt:chat|chat]]", null, true, WIKTIONARY_URL),
            error(text, bare, "[[:wikt:chien|chien]]", null, false, bare),
            error(
                text,
                withoutText,
                "[[:wikt:rat|rat]]",
                null,
                false,
                "https://fr.wiktionary.org/wiki/rat"),
            error(
                text,
                template,
                "[[:wikt:loup|Loup]]",
                null,
                false,
                "https://fr.wiktionary.org/wiki/loup"),
            error(
                text,
                english,
                "[[:en:Paris|Paris]]",
                check("en", "Paris", "Paris"),
                false,
                EN_URL + "Paris"));
  }

  @DisplayName("should report links to non local wikis when only_local is false")
  @Test
  void reportNonLocalWikisWithYamlConfiguration() {
    // GIVEN
    givenYamlConfiguration("only_language: false\nonly_local: false");
    final String other = "[https://www.google.com/maps?q=chat chat]";
    final String text = String.join(" ", GOOGLE_LINK, other);

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, GOOGLE_LINK, "[[:google:chat|chat]]", null, false, GOOGLE_URL));
  }

  @DisplayName("should use only the YAML configuration when it exists")
  @Test
  void ignoreLegacyWithYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_091_prio_frwiki", "3", "error_091_only_language_frwiki", "false"),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse("only_local: true"))));

    // WHEN
    final List<CheckError> errors = analyze("Lyon", WIKTIONARY_LINK);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should replace the whole link template, with the legacy configuration")
  @Test
  void fixLinkTemplatesWithLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_091_link_templates_frwiki", "Lien web|url|titre"));
    final String template = "{{Lien web|url=" + EN_URL + "Berlin|titre=Berlin city}}";
    final String text = "<ref>" + template + "</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                template,
                "[[:en:Berlin|Berlin city]]",
                check("en", "Berlin", "Berlin city"),
                false,
                EN_URL + "Berlin"));
  }

  @DisplayName("should replace the whole link template, with the YAML configuration")
  @Test
  void fixLinkTemplatesWithYamlConfiguration() {
    // GIVEN
    givenYamlConfiguration(
        "link_templates:\n  - template: Lien web\n    url: url\n    text: titre");
    final String template = "{{Lien web|url=" + EN_URL + "Berlin|titre=Berlin city}}";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", template);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                template,
                template,
                "[[:en:Berlin|Berlin city]]",
                check("en", "Berlin", "Berlin city"),
                false,
                EN_URL + "Berlin"));
  }

  @DisplayName("should suggest the templates of error 68, with the legacy configuration")
  @Test
  void suggestTemplatesWithLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(
            "error_068_template_frwiki",
            LIEN_TEMPLATE + "\nIll|titre|langue|original|texte",
            "error_091_only_language_frwiki",
            "false"));
    final String withText = "[https://de.wikipedia.org/wiki/Paris#Geschichte Ville]";
    final String bare = EN_URL + "Tour_Eiffel";
    final String text = String.join(" ", withText, bare, WIKTIONARY_LINK);

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .usingRecursiveFieldByFieldElementComparator(TextInputComparison.BY_REPLACEMENT)
        .containsExactly(
            error(
                text,
                withText,
                "[[:de:Paris#Geschichte|Ville]]",
                check("de", "Paris", "Ville"),
                false,
                "https://de.wikipedia.org/wiki/Paris#Geschichte",
                textInput("{{Lien}}", "{{Lien|trad=Paris|lang=de|fr=", "|texte=Ville}}", "Ville"),
                textInput(
                    "{{Ill}}", "{{Ill|titre=", "|langue=de|original=Paris|texte=Ville}}", "Ville")),
            error(
                text,
                bare,
                "[[:en:Tour Eiffel|Tour Eiffel]]",
                check("en", "Tour Eiffel", "Tour Eiffel"),
                false,
                bare,
                textInput(
                    "{{Lien}}",
                    "{{Lien|trad=Tour Eiffel|fr=",
                    "|texte=Tour Eiffel}}",
                    "Tour Eiffel"),
                textInput(
                    "{{Ill}}",
                    "{{Ill|titre=",
                    "|langue=en|original=Tour Eiffel|texte=Tour Eiffel}}",
                    "Tour Eiffel")),
            error(text, WIKTIONARY_LINK, "[[:wikt:chat|chat]]", null, true, WIKTIONARY_URL));
  }

  @DisplayName("should suggest the templates of error 68, with the YAML configuration")
  @Test
  void suggestTemplatesWithYamlConfiguration() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(
                    "error_091_prio_frwiki",
                    "3",
                    "error_068_prio_frwiki",
                    "3",
                    "error_068_template_frwiki",
                    LIEN_TEMPLATE),
                Map.of(),
                "frwiki")
            .withParameters(
                Map.of(
                    68,
                    CheckAlgorithmParameters.parse(
                        """
                        template:
                          - template: Ill
                            local_title: titre
                            language: langue=en
                            distant_title: original
                            text: texte
                            order: [langue, original]
                        """))));
    final String link = "[" + EN_URL + "Rome Ville éternelle]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", link);

    // THEN
    Assertions.assertThat(errors)
        .usingRecursiveFieldByFieldElementComparator(TextInputComparison.BY_REPLACEMENT)
        .containsExactly(
            error(
                link,
                link,
                "[[:en:Rome|Ville éternelle]]",
                check("en", "Rome", "Ville éternelle"),
                false,
                EN_URL + "Rome",
                textInput(
                    "{{Ill}}",
                    "{{Ill|original=Rome|titre=",
                    "|texte=Ville éternelle}}",
                    "Ville éternelle")));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError error(
      final String text,
      final String link,
      final String replacement,
      @Nullable final LanguageLinkCheck check,
      final boolean automatic,
      final String url,
      final TextInput... textInputs) {
    final int begin = text.indexOf(link);
    final List<Suggestion> suggestions =
        Stream.of(
                Stream.of(new Replacement(replacement, automatic)),
                Stream.ofNullable(check),
                Stream.of(textInputs),
                Stream.of(new ExternalView("External Viewer", url)))
            .<Suggestion>flatMap(Function.identity())
            .toList();
    return new CheckError(ALGORITHM, begin, begin + link.length(), suggestions);
  }

  private static CheckError imageError(
      final String text, final String url, final Replacement... replacements) {
    final int end = text.indexOf(url) + url.length();
    return new CheckError(
        ALGORITHM,
        text.lastIndexOf("|lien=", end),
        end,
        Stream.<Suggestion>concat(
                Stream.of(replacements), Stream.of(new ExternalView("External Viewer", url)))
            .toList());
  }

  private static CheckError timelineError(
      final String text, final String link, final String url, final Replacement... replacements) {
    final int begin = text.indexOf(link);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + link.length(),
        Stream.<Suggestion>concat(
                Stream.of(replacements), Stream.of(new ExternalView("External Viewer", url)))
            .toList());
  }

  private static LanguageLinkCheck check(
      final String language, final String title, final String text) {
    return new LanguageLinkCheck(
        "Check language links",
        language + ".wikipedia.org",
        title,
        title,
        Stream.of(text, title).distinct().toList());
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

  private void givenLegacyConfiguration(final Map<String, String> parameters) {
    final Map<String, String> properties = new HashMap<>(parameters);
    properties.put("error_091_prio_frwiki", "3");
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private void givenYamlConfiguration(final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of("error_091_prio_frwiki", "3"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }
}
