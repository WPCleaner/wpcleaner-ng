package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a064;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.jspecify.annotations.Nullable;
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

@CheckSpringBootTest
class CheckAlgorithm064Test {

  private static final int ALGORITHM = 64;

  @Autowired private CheckAlgorithm064 algorithm;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenApostropheTemplate(null);
  }

  @DisplayName("should automatically fix links whose text is the target")
  @Test
  void fixLinksEqualToText() {
    // GIVEN
    final String text =
        "[[Paris|Paris]] [[paris|Paris]] [[Paris|paris]] [[:Catégorie:Lyon|Catégorie:Lyon]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    final int second = text.indexOf("[[paris");
    final int third = text.indexOf("[[Paris|paris");
    final int fourth = text.indexOf("[[:");
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, "[[Paris|Paris]]", new Replacement("[[Paris]]", true)),
            error(second, "[[paris|Paris]]", new Replacement("[[Paris]]", true)),
            error(third, "[[Paris|paris]]", new Replacement("[[paris]]", true)),
            error(
                fourth,
                "[[:Catégorie:Lyon|Catégorie:Lyon]]",
                new Replacement("[[:Catégorie:Lyon]]", true)));
  }

  @DisplayName("should not report links whose text differs from the target")
  @Test
  void ignoreOtherLinks() {
    // GIVEN
    final String text =
        "[[Paris]] [[Paris|Lyon]] [[Paris#Histoire|Paris]] [[Paris|Paris']]"
            + " [[Paris|Paris|Lyon]] [[Paris|{{Paris}}]] [[Paris|]] [[Paris|:Paris]] [[/Sub|/Sub]]"
            + " [[Paris|<nowiki>#</nowiki>Paris]] ''[[Paris|<nowiki/>'Paris]]''";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should automatically fix interwiki links whose text is the link")
  @Test
  void fixInterwikiLinksEqualToText() {
    // GIVEN
    final String text =
        "[[wikt:|wikt:]] [[wikt:chat|Wikt:chat]] [[:en:Paris|en:Paris]]"
            + " [[wikt:chat|''wikt:chat'']]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    final int second = text.indexOf("[[wikt:chat");
    final int third = text.indexOf("[[:en");
    final int fourth = text.lastIndexOf("[[");
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, "[[wikt:|wikt:]]", new Replacement("[[wikt:]]", true)),
            error(second, "[[wikt:chat|Wikt:chat]]", new Replacement("[[Wikt:chat]]", true)),
            error(third, "[[:en:Paris|en:Paris]]", new Replacement("[[:en:Paris]]", true)),
            error(
                fourth,
                "[[wikt:chat|''wikt:chat'']]",
                new Replacement("''[[wikt:chat]]''", true),
                new Replacement("''[[wikt:chat]]", false),
                new Replacement("[[wikt:chat]]''", false),
                new Replacement("[[wikt:chat]]", false)));
  }

  @DisplayName("should not report interwiki links whose text differs from the link")
  @Test
  void ignoreOtherInterwikiLinks() {
    // GIVEN
    final String text =
        "[[wikt:chat|chat]] [[:en:Paris|en: Paris]] [[:en:Paris|:en:Paris]]"
            + " [[wikt:chat#Nom|wikt:chat]] [[wikt:chat|wikt:Chat]] [[wikt:chat]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should fix manually links whose text contains underscores")
  @Test
  void fixLinksWithUnderscores() {
    // GIVEN
    final String text = "[[Tour Eiffel|Tour_Eiffel]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                text,
                new Replacement("[[Tour_Eiffel]]", false),
                new Replacement("[[Tour Eiffel]]", false)));
  }

  @DisplayName("should keep no-break and thin spaces written as entities in the link text")
  @Test
  void fixLinksWithSpaceEntities() {
    // GIVEN
    final String text =
        "[[12 mars|12&nbsp;mars]] [[12 mars|12&#8239;mars]] [[12 mars|12&#x2009;mars]]"
            + " [[12 mars|12 mars&#35;Histoire]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    final int second = text.indexOf("[[12 mars|12&#8239;");
    final int third = text.indexOf("[[12 mars|12&#x2009;");
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, "[[12 mars|12&nbsp;mars]]", new Replacement("[[12&nbsp;mars]]", true)),
            error(second, "[[12 mars|12&#8239;mars]]", new Replacement("[[12&#8239;mars]]", true)),
            error(
                third, "[[12 mars|12&#x2009;mars]]", new Replacement("[[12&#x2009;mars]]", true)));
  }

  @DisplayName("should ignore comments in links but fix them manually")
  @Test
  void fixLinksWithComments() {
    // GIVEN
    final String first = "[[<!-- a --> espagnol|Espagnol]]";
    final String second = "[[Thales|Thales<!-- b -->]]";
    final String third = "[[Nantes|Nantes]]";
    final String text = first + " " + second + " " + third + "<!-- c -->";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, first, new Replacement("[[Espagnol]]", false)),
            error(first.length() + 1, second, new Replacement("[[Thales]]", false)),
            error(text.indexOf(third), third, new Replacement("[[Nantes]]", true)));
  }

  @DisplayName("should fix links to an anchor whose text is the anchor")
  @Test
  void fixAnchorLinks() {
    // GIVEN
    final String first = "[[#Histoire|''#Histoire'']]";
    final String third = "[[#Histoire|#Histoire]]";
    final String text = first + " [[#Histoire|#histoire]] " + third;

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                first,
                new Replacement("''[[#Histoire]]''", true),
                new Replacement("''[[#Histoire]]", false),
                new Replacement("[[#Histoire]]''", false),
                new Replacement("[[#Histoire]]", false)),
            error(text.indexOf(third), third, new Replacement("[[#Histoire]]", true)));
  }

  @DisplayName("should fix manually categories whose sort key is the category")
  @Test
  void fixCategoriesWithCategoryAsSortKey() {
    // GIVEN
    final String first = "[[Catégorie:Duc de Mazovie|Catégorie:Duc de Mazovie]]";
    final String second = "[[Category:Villes|catégorie:villes]]";
    final String text = first + " " + second + " [[Catégorie:A|A]] [[Catégorie:B]] [[C|C]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, first, new Replacement("[[Catégorie:Duc de Mazovie]]", false)),
            error(first.length() + 1, second, new Replacement("[[Category:Villes]]", false)),
            error(text.indexOf("[[C|"), "[[C|C]]", new Replacement("[[C]]", true)));
  }

  @DisplayName("should fix manually links whose text ends with a line break")
  @Test
  void fixLinksWithLineBreak() {
    // GIVEN
    final String text = "[[Paris|Paris <br />]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(0, text, new Replacement("[[Paris]]<br />", false)));
  }

  @DisplayName("should move quotes and punctuation around the text out of the link")
  @Test
  void fixLinksWithPadding() {
    // GIVEN
    final String text = "[[Paris|«Paris»]] [[Paris|''Paris'']] l'[[Paris|Paris»]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    final int second = text.indexOf("[[Paris|''");
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, "[[Paris|«Paris»]]", new Replacement("«[[Paris]]»", true)),
            error(
                second,
                "[[Paris|''Paris'']]",
                new Replacement("''[[Paris]]''", true),
                new Replacement("''[[Paris]]", false),
                new Replacement("[[Paris]]''", false),
                new Replacement("[[Paris]]", false)),
            error(text.lastIndexOf("[["), "[[Paris|Paris»]]", new Replacement("[[Paris]]»", true)));
  }

  @DisplayName("should move a stray dot before the text out of the link")
  @Test
  void fixLinksWithLeadingDot() {
    // GIVEN
    final String text = "[[Paris|.Paris]] [[Annette Wieviorka|.Annette Wieviorka]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, "[[Paris|.Paris]]", new Replacement(".[[Paris]]", true)),
            error(
                text.lastIndexOf("[["),
                "[[Annette Wieviorka|.Annette Wieviorka]]",
                new Replacement(".[[Annette Wieviorka]]", true)));
  }

  @DisplayName("should not report a dot before a file extension or a number")
  @Test
  void ignoreLinksWithFileExtensionOrNumber() {
    // GIVEN
    final String text = "[[Deb|.deb]] [[PDF|.PDF]] [[280 British|.280 British]] [[22|.22]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should move non-breaking spaces around the text out of the link")
  @Test
  void fixLinksWithNonBreakingSpaces() {
    // GIVEN
    final String text =
        "[[Paris|«\u202FParis\u202F»]] [[Paris|«\u00A0Paris\u00A0»]] [[Paris|«&nbsp;Paris&nbsp;»]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                0,
                "[[Paris|«\u202FParis\u202F»]]",
                new Replacement("«\u202F[[Paris]]\u202F»", true)),
            error(
                text.indexOf("[[Paris|«\u00A0"),
                "[[Paris|«\u00A0Paris\u00A0»]]",
                new Replacement("«\u00A0[[Paris]]\u00A0»", true)),
            error(
                text.lastIndexOf("[["),
                "[[Paris|«&nbsp;Paris&nbsp;»]]",
                new Replacement("«&nbsp;[[Paris]]&nbsp;»", true)));
  }

  @DisplayName("should suggest removing apostrophes around punctuation after the link")
  @Test
  void fixLinksFollowedByPunctuationBetweenApostrophes() {
    // GIVEN
    final String first = "''[[Paris|Paris]]'', ''Lyon'' ";
    final String text = first + "''[[Paris|Paris]]''. '''Lyon'''";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                2,
                "[[Paris|Paris]]'', ''",
                new Replacement("[[Paris]]'', ''", true),
                new Replacement("[[Paris]], ", false)),
            error(first.length() + 2, "[[Paris|Paris]]", new Replacement("[[Paris]]", true)));
  }

  @DisplayName("should first suggest removing apostrophes around punctuation for manual fixes")
  @Test
  void fixManuallyLinksFollowedByPunctuationBetweenApostrophes() {
    // GIVEN
    final String text = "''[[Paris|«Paris»]]''. ''Lyon''";

    // WHEN
    final List<CheckError> errors = analyze("Utilisateur:Bob", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                2,
                "[[Paris|«Paris»]]''. ''",
                new Replacement("«[[Paris]]». ", false),
                new Replacement("«[[Paris]]»''. ''", false)));
  }

  @DisplayName("should fix manually links with padding outside the main namespace")
  @Test
  void fixLinksWithPaddingOutsideMainNamespace() {
    // GIVEN
    final String text = "[[Paris|«Paris»]]";

    // WHEN
    final List<CheckError> errors = analyze("Utilisateur:Bob", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(0, text, new Replacement("«[[Paris]]»", false)));
  }

  @DisplayName("should fix manually links whose padding would merge with apostrophes around")
  @Test
  void fixLinksWithApostrophesAround() {
    // GIVEN
    givenApostropheTemplate("'");
    final String text = "l'[[Paris|''Paris'']]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                1,
                text.length(),
                List.of(
                    new Replacement("'''[[Paris]]''", false),
                    new Replacement("{{'}}''[[Paris]]''", false),
                    new Replacement("'''[[Paris]]", false),
                    new Replacement("{{'}}''[[Paris]]", false),
                    new Replacement("'[[Paris]]''", false),
                    new Replacement("{{'}}[[Paris]]''", false),
                    new Replacement("'[[Paris]]", false),
                    new Replacement("{{'}}[[Paris]]", false))));
  }

  @DisplayName("should suggest the apostrophe template on each side of the link")
  @Test
  void fixLinksWithApostrophesOnBothSides() {
    // GIVEN
    givenApostropheTemplate("'");
    final String text = "l'[[Paris|''Paris'']]'s";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .startsWith(
            new Replacement("'''[[Paris]]'''", false),
            new Replacement("{{'}}''[[Paris]]''{{'}}", false),
            new Replacement("{{'}}''[[Paris]]'''", false),
            new Replacement("'''[[Paris]]''{{'}}", false));
  }

  @DisplayName("should automatically fix links combining bold and italic around and inside")
  @Test
  void fixLinksWithBoldAndItalic() {
    // GIVEN
    final String first = "'''[[Paris|''paris'']]'''";
    final String second = "''[[Paris|'''Paris''']]''";
    final String text = first + " " + second;

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, error -> error.replacements().getFirst())
        .containsExactly(
            Assertions.tuple(0, first.length(), new Replacement("'''''[[paris]]'''''", true)),
            Assertions.tuple(
                first.length() + 1, text.length(), new Replacement("'''''[[Paris]]'''''", true)));
  }

  @DisplayName(
      "should automatically fix links combining bold and italic with an apostrophe in the title")
  @Test
  void fixLinksWithBoldAndItalicAndApostropheInTitle() {
    // GIVEN
    final String text = "'''[[L'Oréal|''L'Oréal'']]'''";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, error -> error.replacements().getFirst())
        .containsExactly(
            Assertions.tuple(0, text.length(), new Replacement("'''''[[L'Oréal]]'''''", true)));
  }

  @DisplayName("should fix manually links combining bold and italic with other apostrophes")
  @Test
  void fixLinksWithBoldAndItalicAndOtherApostrophes() {
    // GIVEN
    final String text =
        "'''[[Paris|''Paris'']]'' ''''[[Paris|''Paris'']]'''' '''[[Paris|'''Paris''']]'''";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .hasSize(3)
        .allSatisfy(
            error ->
                Assertions.assertThat(error.replacements())
                    .extracting(Replacement::automatic)
                    .containsOnly(false));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  @DisplayName("should fix manually links whose padding would merge with apostrophes after")
  @Test
  void fixLinksWithApostropheAfter() {
    // GIVEN
    final String text = "[[Paris|''Paris'']]'s [[Paris|Paris‘]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    final int quote = text.indexOf("[[Paris|Paris‘");
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, error -> error.replacements().getFirst())
        .containsExactly(
            Assertions.tuple(0, text.indexOf("'s") + 1, new Replacement("''[[Paris]]'''", false)),
            Assertions.tuple(quote, text.length(), new Replacement("[[Paris]]‘", false)));
  }

  private static CheckError error(
      final int begin, final String link, final Replacement... replacements) {
    return new CheckError(ALGORITHM, begin, begin + link.length(), List.of(replacements));
  }

  private void givenApostropheTemplate(@Nullable final String template) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(
            template == null ? Map.of() : Map.of("general_apostrophe_template", template),
            Map.of()));
  }
}
