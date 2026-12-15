package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm513Test {

  private static final int ALGORITHM = 513;
  private static final String URL = "https://example.org/page";
  private static final String LINK_START = "[" + URL + " ";

  @Autowired private CheckAlgorithm513 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report an internal link that is the whole text of an external link")
  @Test
  void reportWholeInternalLink() {
    // GIVEN
    final String link = LINK_START + "[[Paris]]]";

    // WHEN
    final List<CheckError> errors = analyze("Voir " + link + ".");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                5,
                link,
                new Replacement("[[Paris]]", false),
                new Replacement(LINK_START + "Paris]", "[... Paris]", false)));
  }

  @DisplayName("should not report external links without an internal link or a configured template")
  @Test
  void ignoreOtherExternalLinks() {
    // GIVEN
    final String text =
        "[[Paris]] ["
            + URL
            + "] "
            + URL
            + " ["
            + URL
            + " Paris] [[Lyon|"
            + URL
            + "]] "
            + LINK_START
            + "{{Lnobr|Paris}}] "
            + LINK_START
            + "a [[b] [[Paris]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should suggest to close the external link before the internal link")
  @Test
  void closeLinkBeforeInternalLink() {
    // GIVEN
    final String link = LINK_START + "Article sur [[Paris]]]";

    // WHEN
    final List<CheckError> errors = analyze(link);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                link,
                new Replacement(
                    LINK_START + "Article sur] [[Paris]]", "[... Article sur] [[Paris]]", false),
                new Replacement(
                    LINK_START + "Article sur Paris]", "[... Article sur Paris]", false)));
  }

  @DisplayName("should close automatically the external link before punctuation")
  @Test
  void closeLinkBeforePunctuation() {
    // GIVEN
    final String comma = LINK_START + "Article, [[Paris|la ville]]]";
    final String period = LINK_START + "Article. [[Paris]]]";
    final String text = comma + " " + period;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                comma,
                new Replacement(
                    LINK_START + "Article], [[Paris|la ville]]",
                    "[... Article], [[Paris|la ville]]",
                    true),
                new Replacement(
                    LINK_START + "Article, la ville]", "[... Article, la ville]", false)),
            error(
                comma.length() + 1,
                period,
                new Replacement(
                    LINK_START + "Article.] [[Paris]]", "[... Article.] [[Paris]]", true),
                new Replacement(LINK_START + "Article. Paris]", "[... Article. Paris]", false)));
  }

  @DisplayName(
      "should not close automatically the external link when text follows the internal link")
  @Test
  void closeLinkManuallyWithTextAfter() {
    // GIVEN
    final String link = LINK_START + "Article, [[Paris]] et Lyon]";

    // WHEN
    final List<CheckError> errors = analyze(link);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                link,
                new Replacement(
                    LINK_START + "Article], [[Paris]] et Lyon",
                    "[... Article], [[Paris]] et Lyon",
                    false),
                new Replacement(
                    LINK_START + "Article, Paris et Lyon]",
                    "[... Article, Paris et Lyon]",
                    false)));
  }

  @DisplayName("should suggest to move the internal link before the external link")
  @Test
  void moveInternalLinkBeforeLink() {
    // GIVEN
    final String link = LINK_START + "[[Paris]], la ville]";

    // WHEN
    final List<CheckError> errors = analyze(link);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                link,
                new Replacement(
                    "[[Paris]], " + LINK_START + "la ville]", "[[Paris]], [... la ville]", false),
                new Replacement(LINK_START + "Paris, la ville]", "[... Paris, la ville]", false)));
  }

  @DisplayName("should widen the internal link to its formatting")
  @Test
  void widenToFormatting() {
    // GIVEN
    final String link = LINK_START + "Article ''[[Paris]]''.]";
    final String boldItalic = LINK_START + "Article '''''[[Lyon]]'''''.]";
    final String first = LINK_START + "''[[Marseille]]'' guide]";

    // WHEN
    final List<CheckError> errors = analyze(String.join(" ", link, boldItalic, first));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                link,
                new Replacement(
                    LINK_START + "Article] ''[[Paris]]''.", "[... Article] ''[[Paris]]''.", false),
                new Replacement(
                    LINK_START + "Article ''Paris''.]", "[... Article ''Paris''.]", false)),
            error(
                link.length() + 1,
                boldItalic,
                new Replacement(
                    LINK_START + "Article] '''''[[Lyon]]'''''.",
                    "[... Article] '''''[[Lyon]]'''''.",
                    false),
                new Replacement(
                    LINK_START + "Article '''''Lyon'''''.]",
                    "[... Article '''''Lyon'''''.]",
                    false)),
            error(
                link.length() + boldItalic.length() + 2,
                first,
                new Replacement(
                    "''[[Marseille]]'' " + LINK_START + "guide]",
                    "''[[Marseille]]'' [... guide]",
                    false),
                new Replacement(
                    LINK_START + "''Marseille'' guide]", "[... ''Marseille'' guide]", false)));
  }

  @DisplayName("should widen the extra text to quotation marks on both sides of the internal link")
  @Test
  void widenToQuotationMarks() {
    // GIVEN
    final String quoted = LINK_START + "Article \"[[Paris]]\"]";
    final String openingOnly = LINK_START + "Article \"[[Lyon]] suite]";
    final String closingOnly = LINK_START + "Article [[Nice]]\" suite]";

    // WHEN
    final List<CheckError> errors = analyze(String.join(" ", quoted, openingOnly, closingOnly));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                quoted,
                new Replacement(
                    LINK_START + "Article] \"[[Paris]]\"", "[... Article] \"[[Paris]]\"", false),
                new Replacement(
                    LINK_START + "Article \"Paris\"]", "[... Article \"Paris\"]", false)),
            error(
                quoted.length() + 1,
                openingOnly,
                new Replacement(
                    LINK_START + "Article \"][[Lyon]] suite",
                    "[... Article \"][[Lyon]] suite",
                    false),
                new Replacement(
                    LINK_START + "Article \"Lyon suite]", "[... Article \"Lyon suite]", false)),
            error(
                quoted.length() + openingOnly.length() + 2,
                closingOnly,
                new Replacement(
                    LINK_START + "Article] [[Nice]]\" suite",
                    "[... Article] [[Nice]]\" suite",
                    false),
                new Replacement(
                    LINK_START + "Article Nice\" suite]", "[... Article Nice\" suite]", false)));
  }

  @DisplayName("should use the internal links of links_first, links_last and links_full")
  @Test
  void useLinksFromLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(
            "error_513_links_first_frwiki",
            "Le Monde\nArte",
            "error_513_links_last_frwiki",
            "AllMusic",
            "error_513_links_full_frwiki",
            "Fauna Europaea|" + URL + "\nGallica|"));
    final String first = LINK_START + "[[Le Monde]], la ville]";
    final String last = LINK_START + "Biographie [[allMusic]]]";
    final String full = LINK_START + "[[Fauna Europaea]]]";
    final String anyUrl = LINK_START + "[[Gallica]]]";
    final String notLast = LINK_START + "Biographie [[AllMusic]] et suite]";

    // WHEN
    final List<CheckError> errors = analyze(String.join(" ", first, last, full, anyUrl, notLast));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                first,
                new Replacement(
                    "[[Le Monde]], " + LINK_START + "la ville]",
                    "[[Le Monde]], [... la ville]",
                    true),
                new Replacement(
                    LINK_START + "Le Monde, la ville]", "[... Le Monde, la ville]", false)),
            error(
                first.length() + 1,
                last,
                new Replacement(
                    LINK_START + "Biographie] [[allMusic]]", "[... Biographie] [[allMusic]]", true),
                new Replacement(
                    LINK_START + "Biographie allMusic]", "[... Biographie allMusic]", false)),
            error(
                first.length() + last.length() + 2,
                full,
                new Replacement("[[Fauna Europaea]]", true),
                new Replacement(LINK_START + "Fauna Europaea]", "[... Fauna Europaea]", false)),
            error(
                first.length() + last.length() + full.length() + 3,
                anyUrl,
                new Replacement("[[Gallica]]", true),
                new Replacement(LINK_START + "Gallica]", "[... Gallica]", false)),
            error(
                first.length() + last.length() + full.length() + anyUrl.length() + 4,
                notLast,
                new Replacement(
                    LINK_START + "Biographie] [[AllMusic]] et suite",
                    "[... Biographie] [[AllMusic]] et suite",
                    false),
                new Replacement(
                    LINK_START + "Biographie AllMusic et suite]",
                    "[... Biographie AllMusic et suite]",
                    false)));
  }

  @DisplayName("should not use links_full for another URL")
  @Test
  void ignoreLinksFullForOtherUrl() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_513_links_full_frwiki", "Paris|https://example.org/"));
    final String link = LINK_START + "[[Paris]]]";

    // WHEN
    final List<CheckError> errors = analyze(link);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                link,
                new Replacement("[[Paris]]", false),
                new Replacement(LINK_START + "Paris]", "[... Paris]", false)));
  }

  @DisplayName("should use the texts of texts_before and texts_after")
  @Test
  void useTextsFromLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(
            "error_513_texts_before_frwiki",
            "dans|true\nà",
            "error_513_texts_after_frwiki",
            "consulté\nle\n\\d\\d\\d\\d\n[invalid"));
    final String before = LINK_START + "Article dans [[Le Monde]]]";
    final String manual = LINK_START + "Article à [[Lyon]]]";
    final String after = LINK_START + "[[Paris]] consulté le 2020]";
    final String upperCase = LINK_START + "Article DANS [[Nice]]]";
    final String insideWord = LINK_START + "Ardans [[Lille]]]";

    // WHEN
    final List<CheckError> errors =
        analyze(String.join(" ", before, manual, after, upperCase, insideWord));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                before,
                new Replacement(
                    LINK_START + "Article] dans [[Le Monde]]",
                    "[... Article] dans [[Le Monde]]",
                    true),
                new Replacement(
                    LINK_START + "Article dans Le Monde]", "[... Article dans Le Monde]", false)),
            error(
                before.length() + 1,
                manual,
                new Replacement(
                    LINK_START + "Article] à [[Lyon]]", "[... Article] à [[Lyon]]", false),
                new Replacement(LINK_START + "Article à Lyon]", "[... Article à Lyon]", false)),
            error(
                before.length() + manual.length() + 2,
                after,
                new Replacement("[[Paris]]", false),
                new Replacement(
                    "[[Paris]] " + LINK_START + "consulté le 2020]",
                    "[[Paris]] [... consulté le 2020]",
                    false),
                new Replacement(
                    LINK_START + "Paris consulté le 2020]", "[... Paris consulté le 2020]", false)),
            error(
                before.length() + manual.length() + after.length() + 3,
                upperCase,
                new Replacement(
                    LINK_START + "Article] DANS [[Nice]]", "[... Article] DANS [[Nice]]", true),
                new Replacement(
                    LINK_START + "Article DANS Nice]", "[... Article DANS Nice]", false)),
            error(
                before.length() + manual.length() + after.length() + upperCase.length() + 4,
                insideWord,
                new Replacement(LINK_START + "Ardans] [[Lille]]", "[... Ardans] [[Lille]]", false),
                new Replacement(LINK_START + "Ardans Lille]", "[... Ardans Lille]", false)));
  }

  @DisplayName("should replace the templates of the templates parameter")
  @Test
  void replaceTemplatesFromLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(
            "error_513_templates_frwiki",
            "Lnobr|nobr|true\nMonarque|Monarque-\n{{XIe siècle}}|{{s-\\|XI}}|true"));
    final String nobr = LINK_START + "Ville de {{lnobr|Paris}}]";
    final String monarque = LINK_START + "Roi {{Monarque|Louis|XIV}}]";
    final String century = LINK_START + "Art du {{XIe siècle}}]";

    // WHEN
    final List<CheckError> errors = analyze(String.join(" ", nobr, monarque, century));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                nobr.length(),
                List.of(
                    new Replacement(
                        LINK_START + "Ville de {{nobr|Paris}}]",
                        "[... Ville de {{nobr|Paris}}]",
                        true))),
            new CheckError(
                ALGORITHM,
                nobr.length() + 1,
                nobr.length() + monarque.length() + 1,
                List.of(
                    new Replacement(
                        LINK_START + "Roi {{Monarque-|Louis|XIV}}]",
                        "[... Roi {{Monarque-|Louis|XIV}}]",
                        false))),
            new CheckError(
                ALGORITHM,
                nobr.length() + monarque.length() + 2,
                nobr.length() + monarque.length() + century.length() + 2,
                List.of(
                    new Replacement(
                        LINK_START + "Art du {{s-|XI}}]", "[... Art du {{s-|XI}}]", true))));
  }

  @DisplayName("should extract or report the templates of the templates parameter")
  @Test
  void extractTemplatesFromLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of("error_513_templates_frwiki", "Gallica|||true\nJaponais\nOCLC|||true"));
    final String extracted = LINK_START + "Article, {{Gallica}}]";
    final String whole = LINK_START + "{{Gallica}}]";
    final String reported = LINK_START + "Ville {{Japonais|Tokyo|東京}}]";
    final String notExtracted = LINK_START + "{{OCLC|123}} et suite]";

    // WHEN
    final List<CheckError> errors =
        analyze(String.join(" ", extracted, whole, reported, notExtracted));

    // THEN
    final int wholeBegin = extracted.length() + 1;
    final int reportedBegin = wholeBegin + whole.length() + 1;
    final int notExtractedBegin = reportedBegin + reported.length() + 1;
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                extracted.length(),
                List.of(
                    new Replacement(
                        LINK_START + "Article], {{Gallica}}", "[....], {{Gallica}}", true))),
            new CheckError(
                ALGORITHM,
                wholeBegin,
                wholeBegin + whole.length(),
                List.of(new Replacement("{{Gallica}}", false))),
            error(
                reportedBegin,
                reported,
                new Replacement(
                    LINK_START + "Ville] {{Japonais|Tokyo|東京}}",
                    "[... Ville] {{Japonais|Tokyo|東京}}",
                    false)),
            error(
                notExtractedBegin,
                notExtracted,
                new Replacement(
                    "{{OCLC|123}} " + LINK_START + "et suite]",
                    "{{OCLC|123}} [... et suite]",
                    false)));
  }

  @DisplayName("should report internal links and templates in the parameters of template_params")
  @Test
  void reportTemplateParametersFromLegacyConfiguration() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of(
            "error_513_template_params_frwiki",
            "Cite web|title\nURL|2|true\nEC|titre|true",
            "error_513_templates_frwiki",
            "Lnobr|nobr|true\nJaponais"));
    final String text =
        "{{cite web|url=http://x|title=Guide de [[Paris]]}}"
            + " {{URL|http://x|[[Lyon|la ville]]}}"
            + " {{EC|titre=Voir {{lang|fr|[[Nice]]}}}}"
            + " {{EC|titre={{Lnobr|Paris}} et {{Japonais|Tokyo}}}}"
            + " {{EC|titre={{Japonais|Tokyo}}}}"
            + " {{EC|titre=[http://x a] [[Nice]]}}"
            + " {{EC|auteur=[[Nice]]}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int title = text.indexOf("Guide");
    final int url = text.indexOf("[[Lyon");
    final int lang = text.indexOf("Voir");
    final int nobr = text.indexOf("{{Lnobr");
    final int japonais = text.lastIndexOf("{{Japonais|Tokyo}}}}");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                title,
                title + "Guide de [[Paris]]".length(),
                List.of(new Replacement("Guide de Paris", false))),
            new CheckError(
                ALGORITHM,
                url,
                url + "[[Lyon|la ville]]".length(),
                List.of(new Replacement("la ville", true))),
            new CheckError(
                ALGORITHM,
                lang,
                lang + "Voir {{lang|fr|[[Nice]]}}".length(),
                List.of(new Replacement("Voir {{lang|fr|Nice}}", false))),
            new CheckError(
                ALGORITHM,
                nobr,
                nobr + "{{Lnobr|Paris}} et {{Japonais|Tokyo}}".length(),
                List.of(new Replacement("{{nobr|Paris}} et {{Japonais|Tokyo}}", true))),
            new CheckError(
                ALGORITHM, japonais, japonais + "{{Japonais|Tokyo}}".length(), List.of()));
  }

  @DisplayName("should use the YAML configuration instead of the legacy one")
  @Test
  void useYamlConfiguration() {
    // GIVEN
    givenYamlConfiguration(
        Map.of(
            "error_513_texts_before_frwiki", "dans|true",
            "error_513_links_full_frwiki", "Paris",
            "error_513_templates_frwiki", "Lnobr|nobr|true",
            "error_513_template_params_frwiki", "EC|titre|true"),
        """
        texts_before:
          - automatic: true
          - text: sur
            automatic: true
        texts_after: ['\\d\\d\\d\\d']
        links_first: [Lyon]
        links_last: [Nice]
        links_full:
          - link: Marseille
            url: %s
        templates:
          - template: Lnobr
            replacement: nowrap
          - template: Gallica
            extraction: true
          - template: XIe siècle
            replacement: '{{s-|XI}}'
            full_replacement: true
            automatic: true
        template_params:
          - template: Cite web
            param: title
            automatic: true
        """
            .formatted(URL));
    final String textBefore = LINK_START + "Article sur [[Paris]]]";
    final String textAfter = LINK_START + "[[Lyon]] 2020]";
    final String linkLast = LINK_START + "Biographie [[Nice]]]";
    final String linkFull = LINK_START + "[[Marseille]]]";
    final String nobr = LINK_START + "{{Lnobr|Paris}}]";
    final String extraction = LINK_START + "Article {{Gallica}}]";
    final String century = LINK_START + "Art du {{XIe siècle}}]";
    final String notFull = LINK_START + "[[Paris]]]";
    final String parameters = "{{EC|titre=[[Paris]]}} {{Cite web|title=[[Paris]]}}";

    // WHEN
    final List<CheckError> errors =
        analyze(
            String.join(
                " ",
                textBefore,
                textAfter,
                linkLast,
                linkFull,
                nobr,
                extraction,
                century,
                notFull,
                parameters));

    // THEN
    final int textAfterBegin = textBefore.length() + 1;
    final int linkLastBegin = textAfterBegin + textAfter.length() + 1;
    final int linkFullBegin = linkLastBegin + linkLast.length() + 1;
    final int nobrBegin = linkFullBegin + linkFull.length() + 1;
    final int extractionBegin = nobrBegin + nobr.length() + 1;
    final int centuryBegin = extractionBegin + extraction.length() + 1;
    final int notFullBegin = centuryBegin + century.length() + 1;
    final int parameterBegin =
        notFullBegin + notFull.length() + 1 + parameters.lastIndexOf("[[Paris]]");
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                textBefore,
                new Replacement(
                    LINK_START + "Article] sur [[Paris]]", "[... Article] sur [[Paris]]", true),
                new Replacement(
                    LINK_START + "Article sur Paris]", "[... Article sur Paris]", false)),
            error(
                textAfterBegin,
                textAfter,
                new Replacement("[[Lyon]]", false),
                new Replacement("[[Lyon]] " + LINK_START + "2020]", "[[Lyon]] [... 2020]", true),
                new Replacement(LINK_START + "Lyon 2020]", "[... Lyon 2020]", false)),
            error(
                linkLastBegin,
                linkLast,
                new Replacement(
                    LINK_START + "Biographie] [[Nice]]", "[... Biographie] [[Nice]]", true),
                new Replacement(LINK_START + "Biographie Nice]", "[... Biographie Nice]", false)),
            error(
                linkFullBegin,
                linkFull,
                new Replacement("[[Marseille]]", true),
                new Replacement(LINK_START + "Marseille]", "[... Marseille]", false)),
            new CheckError(
                ALGORITHM,
                nobrBegin,
                nobrBegin + nobr.length(),
                List.of(
                    new Replacement(
                        LINK_START + "{{nowrap|Paris}}]", "[... {{nowrap|Paris}}]", false))),
            new CheckError(
                ALGORITHM,
                extractionBegin,
                extractionBegin + extraction.length(),
                List.of(
                    new Replacement(
                        LINK_START + "Article] {{Gallica}}", "[....] {{Gallica}}", true))),
            new CheckError(
                ALGORITHM,
                centuryBegin,
                centuryBegin + century.length(),
                List.of(
                    new Replacement(
                        LINK_START + "Art du {{s-|XI}}]", "[... Art du {{s-|XI}}]", true))),
            error(
                notFullBegin,
                notFull,
                new Replacement("[[Paris]]", false),
                new Replacement(LINK_START + "Paris]", "[... Paris]", false)),
            new CheckError(
                ALGORITHM,
                parameterBegin,
                parameterBegin + "[[Paris]]".length(),
                List.of(new Replacement("Paris", true))));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
  }

  private static CheckError error(
      final int begin, final String link, final Replacement... replacements) {
    return new CheckError(
        ALGORITHM,
        begin,
        begin + link.length(),
        Stream.<Suggestion>concat(
                Stream.of(replacements), Stream.of(new ExternalView("External Viewer", URL)))
            .toList());
  }

  private void givenLegacyConfiguration(final Map<String, String> parameters) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(withPriority(parameters), Map.of(), "frwiki"));
  }

  private void givenYamlConfiguration(final Map<String, String> parameters, final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(withPriority(parameters), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }

  private static Map<String, String> withPriority(final Map<String, String> parameters) {
    final Map<String, String> properties = new HashMap<>(parameters);
    properties.put("error_513_prio_frwiki", "3");
    return properties;
  }
}
