package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a058;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm058Test {

  private static final int ALGORITHM = 58;

  @Autowired private CheckAlgorithm058 algorithm;

  @DisplayName(
      "should not report headings with a lower case letter or less than 10 upper case letters")
  @Test
  void ignoreHeadingsNotInCapitals() {
    Assertions.assertThat(
            analyze("== ABCDEFGHIJKLMNOp ==\n== aBCDEFGHIJKLMNO ==\n== ABCDE 12345 FGHI ==\n== =="))
        .isEmpty();
  }

  @DisplayName("should report a heading in capitals with the rest of the heading in lower case")
  @Test
  void reportHeadingInCapitals() {
    Assertions.assertThat(analyze("a\n=== ABCDE FGHÉJ ===\nb"))
        .containsExactly(
            new CheckError(
                ALGORITHM, 2, 21, List.of(new Replacement("=== Abcde fghéj ===", false))));
  }

  @DisplayName("should report a heading with exactly 10 upper case letters and other characters")
  @Test
  void reportHeadingWithTenCapitals() {
    Assertions.assertThat(analyze("== 1 ABCDE-FGHIJ 2 == <!-- c -->"))
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, 21, List.of(new Replacement("== 1 abcde-fghij 2 ==", false))));
  }

  @DisplayName("should keep the case of link targets, of links without text and of language links")
  @Test
  void keepLinkTargets() {
    Assertions.assertThat(suggestions("== [[NASA|ABCDE]] [[FGHIJ]] KLM =="))
        .containsExactly("== [[NASA|Abcde]] [[FGHIJ]] klm ==");
    Assertions.assertThat(suggestions("== [[NASA]] ABCDE FGHIJ =="))
        .containsExactly("== [[NASA]] abcde fghij ==");
    Assertions.assertThat(suggestions("== [HTTPS://A.ORG ABCDE] FGHIJ HTTPS://B.ORG =="))
        .containsExactly("== [HTTPS://A.ORG Abcde] fghij HTTPS://B.ORG ==");
    Assertions.assertThat(suggestions("== [[WIKT:ABC|DEFGH]] [[WIKT:IJK]] LMN =="))
        .containsExactly("== [[WIKT:ABC|Defgh]] [[WIKT:IJK]] lmn ==");
    Assertions.assertThat(suggestions("== [[DE:ABC]] DEFGH IJKLM =="))
        .containsExactly("== [[DE:ABC]] Defgh ijklm ==");
  }

  @DisplayName("should keep the case of templates, functions, images and tags")
  @Test
  void keepTemplatesAndTags() {
    Assertions.assertThat(suggestions("== {{ABC|DEF}} {{UC:GH}} GHIJ KLM =="))
        .containsExactly("== {{ABC|DEF}} {{UC:GH}} ghij klm ==");
    Assertions.assertThat(suggestions("== <SPAN STYLE=\"X\">ABCDE</SPAN> <!-- FG --> HIJKL =="))
        .containsExactly("== <SPAN STYLE=\"X\">Abcde</SPAN> <!-- FG --> hijkl ==");
    Assertions.assertThat(suggestions("== ''ABCDE'' <MATH>FG</MATH> HIJ =="))
        .containsExactly("== ''Abcde'' <MATH>FG</MATH> hij ==");
    Assertions.assertThat(suggestions("== {{LC:ABC}} {{{DEF}}} {{PAGENAME}} GHI =="))
        .containsExactly("== {{LC:ABC}} {{{DEF}}} {{PAGENAME}} ghi ==");
    Assertions.assertThat(suggestions("== __TOC__ [[CATÉGORIE:AB]] CDEFG HI PMID 1234 =="))
        .containsExactly("== __TOC__ [[CATÉGORIE:AB]] Cdefg hi PMID 1234 ==");
    Assertions.assertThat(suggestions("== [[FICHIER:A.JPG|B]] CDEFG HIJ =="))
        .containsExactly("== [[FICHIER:A.JPG|B]] cdefg hij ==");
  }

  @DisplayName("should check only the text displayed in the heading")
  @Test
  void checkDisplayedText() {
    Assertions.assertThat(suggestions("== ABCDE FGHIJ [[de:abc]] <!-- c --> [[Catégorie:d]] =="))
        .containsExactly("== Abcde fghij [[de:abc]] <!-- c --> [[Catégorie:d]] ==");
    Assertions.assertThat(suggestions("== [[nasa|ABCDE]] <span style=\"x\">FGHIJ</span> =="))
        .containsExactly("== [[nasa|Abcde]] <span style=\"x\">fghij</span> ==");
    Assertions.assertThat(analyze("== ABC <!-- DEFGHIJKLM --> [[DE:NOPQRSTUVW]] ==")).isEmpty();
  }

  @DisplayName("should not suggest anything when only markup is in capitals")
  @Test
  void reportHeadingWithoutSuggestion() {
    Assertions.assertThat(analyze("== {{ABCDEFGHIJ}} =="))
        .containsExactly(new CheckError(ALGORITHM, 0, 20, List.of()));
  }

  @DisplayName("should report headings in capitals in even namespaces only")
  @Test
  void checkNamespaces() {
    Assertions.assertThat(analyze("Modèle:Paris", "== ABCDEFGHIJ ==")).hasSize(1);
    Assertions.assertThat(analyze("Discussion utilisateur:Paris", "== ABCDEFGHIJ ==")).isEmpty();
  }

  private List<String> suggestions(final String text) {
    return analyze(text).stream()
        .flatMap(error -> error.replacements().stream())
        .map(Replacement::text)
        .toList();
  }

  private List<CheckError> analyze(final String text) {
    return analyze("Paris", text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }
}
