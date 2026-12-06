package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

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
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm069Test {

  private static final int ALGORITHM = 69;
  private static final String USE_TEMPLATE = "error_069_use_template_frwiki";
  private static final String DEFAULT_USE_TEMPLATE = "ISBN|true|true\nISBN|false|false";
  private static final String ISBN_TEMPLATES = "general_isbn_templates";
  private static final String DEFAULT_ISBN_TEMPLATES = "ISBN|1|true\nOuvrage|isbn,isbn2";
  private static final String ISBN = "2266111566";
  private static final String TEXT_ISBN = "ISBN " + ISBN;
  private static final String TEMPLATE_ISBN = "{{ISBN|" + ISBN + "}}";

  @Autowired private CheckAlgorithm069 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(
        Map.of(USE_TEMPLATE, DEFAULT_USE_TEMPLATE), Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES));
  }

  @DisplayName("should report ISBN with a wrong syntax in the text, with manual corrections")
  @Test
  void reportWrongSyntaxInText() {
    // WHEN
    final List<CheckError> errors =
        analyze("A isbn 2266111566 b ISBN: 2266111566 c ISBN 2-07-036822–8 d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 17, textOrTemplate(ISBN)),
            new CheckError(ALGORITHM, 20, 36, textOrTemplate(ISBN)),
            new CheckError(ALGORITHM, 39, 57, textOrTemplate("2-07-036822-8")));
  }

  @DisplayName("should report ISBN with a narrow no-break space before the colon")
  @Test
  void reportNarrowNoBreakSpaceBeforeColon() {
    // WHEN
    final List<CheckError> errors = analyze("A ISBN\u202F: 2266111566 b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 2, 19, textOrTemplate(ISBN)));
  }

  @DisplayName(
      "should report ISBN with hyphens or non-breaking hyphens, replaced with hyphen-minus")
  @Test
  void reportUnicodeHyphens() {
    // WHEN
    final List<CheckError> errors =
        analyze("A ISBN 2\u201107\u2011036822\u20118 b ISBN 2\u201007\u2010036822\u20108 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 20, textOrTemplate("2-07-036822-8")),
            new CheckError(ALGORITHM, 23, 41, textOrTemplate("2-07-036822-8")));
  }

  @DisplayName("should report ISBN behind an EAN prefix, but not other EAN")
  @Test
  void reportIsbnBehindEan() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A EAN 9782266111560 b ean-13: 978-2-266-11156-0 c EAN 3017620422003 d"
                + " JEAN 9782266111560 e EAN 2266111566 f");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 19, textOrTemplate("9782266111560")),
            new CheckError(ALGORITHM, 22, 47, textOrTemplate("978-2-266-11156-0")));
  }

  @DisplayName("should report EAN only in the assigned ISBN ranges")
  @Test
  void reportEanInAssignedIsbnRanges() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A EAN 9791090636071 b EAN 9790230100006 c EAN 9786700000006 d EAN 9783045000004 e");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 2, 19, textOrTemplate("9791090636071")));
  }

  @DisplayName("should not report ISBN behind an EAN prefix when EAN are not checked")
  @Test
  void ignoreEanWhenNotChecked() {
    // GIVEN
    givenConfiguration(
        Map.of(USE_TEMPLATE, DEFAULT_USE_TEMPLATE),
        Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES, "isbn_check_ean", "false"));

    // WHEN
    final List<CheckError> errors = analyze("A EAN 9782266111560 b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should suggest corrections keeping the delimiters on both sides of the ISBN")
  @Test
  void keepDelimiters() {
    // WHEN
    final List<CheckError> errors = analyze("A (isbn 2266111566) b (isbn 2266111566 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                19,
                List.of(
                    new Replacement("(" + TEXT_ISBN + ")", false),
                    new Replacement(TEXT_ISBN, false),
                    new Replacement("(" + TEMPLATE_ISBN + ")", false),
                    new Replacement(TEMPLATE_ISBN, false))),
            new CheckError(
                ALGORITHM,
                23,
                38,
                List.of(new Replacement(TEXT_ISBN, false), new Replacement(TEMPLATE_ISBN, false))));
  }

  @DisplayName("should not report correct ISBN, nor ISBN followed by other characters")
  @Test
  void ignoreCorrectIsbn() {
    // WHEN
    final List<CheckError> errors =
        analyze("A ISBN 2-266-11156-6 b {{ISBN|2266111566}} c ISBN 2266111566X d");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report ISBN inside #invoke")
  @Test
  void ignoreInvoke() {
    // WHEN
    final List<CheckError> errors = analyze("A {{#invoke:Module|f|isbn 2266111566}} b");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should fix automatically a prefix in an ISBN parameter")
  @Test
  void fixPrefixInParameter() {
    // WHEN
    final List<CheckError> errors = analyze("A {{Ouvrage|titre=T|isbn=ISBN 2266111566}} b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 25, 40, List.of(new Replacement(ISBN, true))));
  }

  @DisplayName("should suggest splitting several ISBN in a parameter")
  @Test
  void suggestSeveralValues() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Ouvrage|titre=T|isbn=2266111566, 2070368236}} b"
                + " {{Ouvrage|titre=T|isbn=2266111566 / 2070368236}} c");

    // THEN
    final Replacement split = new Replacement("2266111566 |isbn2=2070368236", false);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 25, 47, List.of(split)),
            new CheckError(ALGORITHM, 75, 98, List.of(split)));
  }

  @DisplayName("should ignore parameters accepted as written")
  @Test
  void ignoreAcceptedAsWritten() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of(USE_TEMPLATE, DEFAULT_USE_TEMPLATE), Map.of(), "frwiki"));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(
            Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES),
            Map.of(
                "accept_this_as_written_prefix",
                "{{Accept",
                "accept_this_as_written_suffix",
                "}}")));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "A {{Ouvrage|isbn={{Accept|ISBN 2266111566}} }} b {{Ouvrage|isbn=ISBN 2266111566}}");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 64, 79, List.of(new Replacement(ISBN, true))));
  }

  @DisplayName("should ignore special values of ISBN parameters")
  @Test
  void ignoreSpecialValues() {
    // GIVEN
    givenConfiguration(
        Map.of(USE_TEMPLATE, DEFAULT_USE_TEMPLATE),
        Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES, "isbn_special_values", "Ouvrage|isbn|n/a"));

    // WHEN
    final List<CheckError> errors =
        analyze("A {{Ouvrage|isbn=n/a}} b {{Ouvrage|isbn2=n/a}} c {{Autre|isbn=n/a}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(41, 62);
  }

  @DisplayName("should ignore parameters containing functions in the Template namespace")
  @Test
  void ignoreFunctionsInTemplatePage() {
    // GIVEN
    final String text = "{{Ouvrage|isbn={{#if:{{{isbn|}}}|{{{isbn}}}}}}}";

    // WHEN
    final List<CheckError> templateErrors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Template:Livre", text));
    final List<CheckError> articleErrors = analyze(text);

    // THEN
    Assertions.assertThat(templateErrors).isEmpty();
    Assertions.assertThat(articleErrors).hasSize(1);
  }

  @DisplayName("should report links to special pages with an ISBN in their text")
  @Test
  void reportSpecialPageLinks() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A [[Spécial:Ouvrages de référence/2266111566|ISBN 2266111566]] b"
                + " [[Spécial:Recherche/2266111566|ISBN 2266111566]] c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 62, textOrTemplate(ISBN)),
            new CheckError(ALGORITHM, 65, 113, textOrTemplate(ISBN)));
  }

  @DisplayName("should report external links with an ISBN in their text")
  @Test
  void reportExternalLinks() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A [http://www.example.com ISBN 2266111566] b"
                + " [http://www.example.com Livre, ISBN 2266111566] c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 42, textOrTemplate(ISBN)),
            new CheckError(
                ALGORITHM,
                45,
                92,
                List.of(
                    new Replacement(
                        "[http://www.example.com Livre], " + TEXT_ISBN,
                        "[http:/...], " + TEXT_ISBN,
                        false),
                    new Replacement(
                        "[http://www.example.com Livre], " + TEMPLATE_ISBN,
                        "[http:/...], " + TEMPLATE_ISBN,
                        false))));
  }

  @DisplayName("should suggest moving an ISBN repeated in an external link")
  @Test
  void reportRepeatedIsbnInExternalLink() {
    // WHEN
    final List<CheckError> errors =
        analyze("A [http://www.example.com Livre, ISBN 2266111566, 2266111566] b");

    // THEN
    final String link = "[http://www.example.com Livre], ";
    final String label = "[http:/...], ";
    final String repeated = ", 2266111566";
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                61,
                List.of(
                    new Replacement(link + TEXT_ISBN, label + TEXT_ISBN, false),
                    new Replacement(link + TEMPLATE_ISBN, label + TEMPLATE_ISBN, false),
                    new Replacement(
                        link + TEXT_ISBN + repeated, label + TEXT_ISBN + repeated, false),
                    new Replacement(
                        link + TEMPLATE_ISBN + repeated,
                        label + TEMPLATE_ISBN + repeated,
                        false))));
  }

  @DisplayName("should fix automatically a link to ISBN followed by a number")
  @Test
  void fixLinkedPrefix() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A [[ISBN]] 2266111566 b <small>([[ISBN]] 2266111566)</small> c"
                + " [[ISBN]] [http://example.com 2266111566] d"
                + " [[ISBN]] [[Spécial:Ouvrages de référence/2266111566|2266111566]] e");

    // THEN
    final List<Replacement> template = List.of(new Replacement(TEMPLATE_ISBN, true));
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 21, template),
            new CheckError(ALGORITHM, 24, 60, template),
            new CheckError(ALGORITHM, 63, 103, template),
            new CheckError(ALGORITHM, 106, 170, template));
  }

  @DisplayName("should fix automatically a link to ISBN followed by a number label and a number")
  @Test
  void fixLinkedPrefixWithNumberLabel() {
    // WHEN
    final List<CheckError> errors =
        analyze("A [[ISBN]] 13: 978-2-266-11156-0 b [[ISBN]] 10 : 2266111566 c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 2, 32, List.of(new Replacement("{{ISBN|978-2-266-11156-0}}", true))),
            new CheckError(ALGORITHM, 35, 59, List.of(new Replacement(TEMPLATE_ISBN, true))));
  }

  @DisplayName("should not fix automatically a link to ISBN without a matching template")
  @Test
  void suggestLinkedPrefixWithoutTemplate() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ([[ISBN]] 2266111566) b [[(ISBN]] 2266111566) c"
                + " [[ISBN]]&nbsp;<span>2266111566</span> d [[(ISBN]] 2266111566 e");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 3, 22, List.of(new Replacement(TEXT_ISBN, false))),
            new CheckError(ALGORITHM, 26, 46, List.of(new Replacement("(" + TEXT_ISBN, false))),
            new CheckError(
                ALGORITHM, 50, 80, List.of(new Replacement("ISBN <span>2266111566", false))),
            new CheckError(ALGORITHM, 90, 110, List.of(new Replacement("(" + TEXT_ISBN, false))));
  }

  @DisplayName("should report a link to ISBN followed by a number in bdi inside nowiki")
  @Test
  void reportLinkedPrefixWithBdiInNowiki() {
    // WHEN
    final List<CheckError> errors = analyze("A [[ISBN]] <nowiki><bdi>2266111566</bdi></nowiki> b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 2, 34, List.of(new Replacement("ISBN <nowiki><bdi>2266111566", false))));
  }

  @DisplayName("should remove automatically a link to ISBN repeating the previous ISBN")
  @Test
  void removeRepeatedLinkedPrefix() {
    // WHEN
    final List<CheckError> errors =
        analyze("A {{ISBN|2266111566}} [[ISBN (identifier)|ISBN]] 2266111566 b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 22, 59, List.of(new Replacement("", true))));
  }

  @DisplayName("should report links to BookSources, internal or interwiki")
  @Test
  void reportBookSources() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A [[Spécial:Ouvrages de référence/2266111566|livre]] b"
                + " [[ex:Special:BookSources/2266111566|livre]] c"
                + " [[Wikipédia:Ouvrages de référence/2266111566|livre]] d");

    // THEN
    final List<Replacement> label = List.of(new Replacement("livre", false));
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 52, label), new CheckError(ALGORITHM, 55, 98, label));
  }

  @DisplayName("should report ISBN in nowiki")
  @Test
  void reportNowiki() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A <nowiki>ISBN 2266111566</nowiki> b <small><nowiki>ISBN 2266111566</nowiki></small>"
                + " c <nowiki>Livre ISBN 2266111566</nowiki> d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 34, textOrTemplate(ISBN)),
            new CheckError(ALGORITHM, 37, 84, textOrTemplate(ISBN)),
            new CheckError(ALGORITHM, 101, 125, List.of()));
  }

  @DisplayName("should report ISBN glued to its prefix in nowiki")
  @Test
  void reportNowikiGluedToPrefix() {
    // WHEN
    final List<CheckError> errors =
        analyze("A <nowiki>ISBN2266111566</nowiki> b <nowiki>ISBNX</nowiki>");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 2, 33, textOrTemplate(ISBN)));
  }

  @DisplayName("should report a number prefix before an ISBN template")
  @Test
  void reportNumberPrefix() {
    // WHEN
    final List<CheckError> errors = analyze("A 10-{{ISBN|2266111566}} b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 24, List.of(new Replacement(TEMPLATE_ISBN, false))));
  }

  @DisplayName("should report a text prefix before an ISBN template")
  @Test
  void reportTextPrefix() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "A ISBN : {{ISBN|2266111566}} b ISBN{{ISBN|2266111566}} c XISBN {{ISBN|2266111566}} d");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 28, List.of(new Replacement(TEMPLATE_ISBN, false))),
            new CheckError(ALGORITHM, 31, 54, List.of(new Replacement(TEMPLATE_ISBN, false))));
  }

  @DisplayName("should read the templates to use from legacy properties")
  @Test
  void useTemplateFromLegacy() {
    // GIVEN
    givenConfiguration(
        Map.of(USE_TEMPLATE, "Lien ISBN|false|false"),
        Map.of(ISBN_TEMPLATES, DEFAULT_ISBN_TEMPLATES));

    // WHEN
    final List<CheckError> errors = analyze("A [[ISBN]] 2266111566 b ([[ISBN]] 2266111566)");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 2, 21, List.of(new Replacement("{{Lien ISBN|2266111566}}", true))),
            new CheckError(ALGORITHM, 25, 44, List.of(new Replacement(TEXT_ISBN, false))));
  }

  @DisplayName("should read the templates to use from YAML, replacing legacy properties")
  @Test
  void useTemplateFromYaml() {
    // GIVEN
    final String yaml =
        """
        use_template:
          - template: Lien ISBN
            parenthesis: true
            small: false
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of(USE_TEMPLATE, DEFAULT_USE_TEMPLATE), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));

    // WHEN
    final List<CheckError> errors = analyze("A [[ISBN]] 2266111566 b ([[ISBN]] 2266111566)");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 21, List.of(new Replacement(TEXT_ISBN, false))),
            new CheckError(
                ALGORITHM, 24, 45, List.of(new Replacement("{{Lien ISBN|2266111566}}", true))));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }

  private void givenConfiguration(
      final Map<String, String> checkWikiProperties, final Map<String, String> generalProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(checkWikiProperties, Map.of(), "frwiki"));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }

  private static List<Replacement> textOrTemplate(final String isbn) {
    return List.of(
        new Replacement("ISBN " + isbn, false), new Replacement("{{ISBN|" + isbn + "}}", false));
  }
}
