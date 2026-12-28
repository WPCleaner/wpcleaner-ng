package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a549;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm549Test {

  private static final int ALGORITHM = 549;

  @Autowired private CheckAlgorithm549 algorithm;

  @DisplayName("should suggest grouping the links or keeping only one of them")
  @Test
  void allSuggestions() {
    Assertions.assertThat(analyze("[[Paris|Pa]] [[Paris|ris]]"))
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                26,
                List.of(
                    new Replacement("[[Paris|Pa ris]]", true),
                    new Replacement("[[Paris|Pa]] ris", false),
                    new Replacement("Pa [[Paris|ris]]", false),
                    new Replacement("[[Paris|Pa]] ", false),
                    new Replacement(" [[Paris|ris]]", false))));
  }

  @CsvSource(
      delimiter = '>',
      textBlock =
          """
          '[[Paris|te]][[Paris|xt]]' > '[[Paris|text]]'
          '[[Paris|a]] [[Paris|b]] [[Paris|c]]' > '[[Paris|a b c]]'
          '[[Paris|a]]\u00A0[[Paris|b]]' > '[[Paris|a\u00A0b]]'
          '[[Paris|a]]<nowiki/>[[Paris|b]]' > '[[Paris|ab]]'
          '[[Paris|a]]<nowiki></nowiki> [[Paris|b]]' > '[[Paris|a b]]'
          '[[Paris|a]][[paris|b]]' > '[[Paris|ab]]'
          '[[Paris#x|a]][[Paris#x|b]]' > '[[Paris#x|ab]]'
          '[[:Category:X|a]][[:Category:X|b]]' > '[[:Category:X|ab]]'
          '[[Paris]] [[Paris|city]]' > '[[Paris|Paris city]]'
          '[[Paris|Par]][[Paris|is]]' > '[[Paris]]'
          '[[Paris|a.]][[Paris|b]]' > '[[Paris|a.b]]'
          '[[Paris|a]][[Paris|<nowiki/>]]' > '[[Paris|a]]'
          """)
  @DisplayName("should group the links automatically")
  @ParameterizedTest
  void groupAutomatically(final String text, final String replacement) {
    Assertions.assertThat(replacements(text)).first().isEqualTo(new Replacement(replacement, true));
  }

  @CsvSource(
      delimiter = '>',
      textBlock =
          """
          '[[Paris|a]] [[Paris|a]]' > '[[Paris|a ]]'
          '[[Paris|a]] [[Paris|A]]' > '[[Paris|a A]]'
          '[[Paris]][[Paris]]' > '[[Paris]]'
          '[[Paris|a]] ''[[Paris|b]]' > '[[Paris|a ''b]]'
          '[[Paris|a]]'' [[Paris|b]]' > '[[Paris|a'' b]]'
          '[[Paris|a'']][[Paris|''b]]' > '[[Paris|a''''b]]'
          '[[Paris|a]][[Paris|<nowiki>b</nowiki>]]' > '[[Paris|a<nowiki>b</nowiki>]]'
          '[[Paris|a]][[Paris|.]]' > '[[Paris|a.]]'
          """)
  @DisplayName("should not group doubtful links automatically")
  @ParameterizedTest
  void groupManually(final String text, final String replacement) {
    Assertions.assertThat(replacements(text))
        .contains(new Replacement(replacement, false))
        .doesNotContain(new Replacement(replacement, true));
  }

  @DisplayName("should move a last link made of punctuation out of the link automatically")
  @Test
  void punctuationLink() {
    Assertions.assertThat(replacements("[[Paris|city]][[Paris|.]]"))
        .filteredOn(Replacement::automatic)
        .containsExactly(new Replacement("[[Paris|city]].", true));
  }

  @CsvSource(
      delimiter = '>',
      textBlock =
          """
          '[[Paris.|city]][[Paris.|.]]' > '[[Paris.|city]].'
          '[[Paris|a]]''[[Paris|x.]]' > '[[Paris|a]]''x.'
          """)
  @DisplayName("should not remove the last link automatically")
  @ParameterizedTest
  void keptLastLink(final String text, final String replacement) {
    Assertions.assertThat(replacements(text)).contains(new Replacement(replacement, false));
  }

  @DisplayName("should not suggest grouping links without any text left")
  @Test
  void emptyTexts() {
    Assertions.assertThat(replacements("[[Paris|<nowiki/>]][[Paris|<nowiki/>]]"))
        .extracting(Replacement::text)
        .doesNotContain("[[Paris|]]");
  }

  @DisplayName("should suggest removing italic markers around links")
  @Test
  void italicLinks() {
    Assertions.assertThat(replacements("[[Paris]]''[[Paris]]''"))
        .first()
        .isEqualTo(new Replacement("''[[Paris]]", true));
  }

  @DisplayName("should not remove italic markers automatically next to apostrophes")
  @ParameterizedTest
  @ValueSource(strings = {"'[[Paris]]''[[Paris]]''", "[[Paris]]''[[Paris]]'''"})
  void italicLinksNextToApostrophes(final String text) {
    Assertions.assertThat(replacements(text))
        .first()
        .isEqualTo(new Replacement("''[[Paris]]", false));
  }

  @DisplayName("should not remove italic markers automatically for three links")
  @Test
  void italicThreeLinks() {
    Assertions.assertThat(replacements("[[Paris]]''[[Paris]][[Paris]]''"))
        .doesNotContain(new Replacement("''[[Paris]][[Paris]]", true));
  }

  @DisplayName("should report each group of links")
  @Test
  void severalGroups() {
    Assertions.assertThat(analyze("[[A|a]][[A|b]], [[A|c]][[A|d]] [[B|e]]"))
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(Assertions.tuple(0, 14), Assertions.tuple(16, 30));
  }

  @DisplayName("should not report links which are not split")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Paris|a]] [[London|b]]",
        "[[Paris#x|a]][[Paris#y|b]]",
        "[[Paris|a]][[Paris#y|b]]",
        "[[Paris|a]], [[Paris|b]]",
        "[[Paris|a]]\n[[Paris|b]]",
        "[[Paris|a]]<br>[[Paris|b]]",
        "[[Paris|a]]<!-- -->[[Paris|b]]",
        "[[Paris|a]]<nowiki>x</nowiki>[[Paris|b]]",
        "[[Paris|a]]s [[Paris|b]]",
        "[[Paris|a]] [[London]] [[Paris|b]]",
        "<nowiki>[[Paris|a]][[Paris|b]]</nowiki>",
        "<!--[[Paris|a]][[Paris|b]]-->",
        "[[Category:A]][[Category:A]]",
        "[[wikt:Paris|a]][[wikt:Paris|b]]"
      })
  void noError(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should not suggest automatic replacements outside of the main namespace")
  @Test
  void otherNamespace() {
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis("Category:Test", "[[A|a]][[A|b]]"));

    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .isNotEmpty()
        .noneMatch(Replacement::automatic);
  }

  private List<Replacement> replacements(final String text) {
    return analyze(text).stream().flatMap(error -> error.replacements().stream()).toList();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }
}
