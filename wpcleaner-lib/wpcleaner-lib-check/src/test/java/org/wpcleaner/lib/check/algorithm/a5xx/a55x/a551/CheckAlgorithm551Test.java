package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a551;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm551Test {

  private static final int ALGORITHM = 551;
  private static final String BEFORE = "Before\n";
  private static final String AFTER = "After";

  @Autowired private CheckAlgorithm551 algorithm;

  @DisplayName("should report and automatically remove a line displaying nothing")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<nowiki/>",
        "<NoWiki />",
        "  <nowiki/> <nowiki/>  ",
        "<nowiki></nowiki>",
        "<nowiki>  </nowiki>",
        "'' ''",
        "''''' '''''",
        "''''' ''' ''",
        "'''<nowiki/>'''",
        "<nowiki\n/>",
        "'' <nowiki\n/> ''"
      })
  void reportAutomatically(final String line) {
    Assertions.assertThat(analyze(BEFORE + line + "\n" + AFTER)).containsExactly(error(line, true));
  }

  @DisplayName("should not automatically remove a line with unbalanced formatting or tags")
  @ParameterizedTest
  @ValueSource(
      strings = {"''", "'''", "'''''", "'' '''", "''''' ''", "''''' '''", "<nowiki>", "</nowiki>"})
  void reportManually(final String line) {
    Assertions.assertThat(analyze(BEFORE + line + "\n" + AFTER))
        .containsExactly(error(line, false));
  }

  @DisplayName("should not report other lines")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "   ",
        "'",
        "''''",
        "''''''",
        "'''''''",
        "''a''",
        "a <nowiki/>",
        "<nowiki/> a",
        "<br />",
        "<nowiki>''</nowiki>",
        "<nowiki>a</nowiki>",
        "<nowiki>\n</nowiki>",
        "<nowiki>a\n</nowiki>",
        "<nowiki>\n''\n</nowiki>",
        "<!--\n''\n-->",
        "<pre>\n''\n</pre>",
        "<source>\n''\n</source>",
        "<syntaxhighlight>\n''\n</syntaxhighlight>",
        "<nowiki/> <!-- comment -->"
      })
  void ignore(final String text) {
    Assertions.assertThat(analyze(BEFORE + text + "\n" + AFTER)).isEmpty();
  }

  @DisplayName("should report each line, including the first and the last ones")
  @Test
  void reportEachLine() {
    Assertions.assertThat(analyze("<nowiki/>\n'' ''\nText\n<nowiki/>"))
        .containsExactly(error(0, 10, true), error(10, 16, true), error(21, 30, true));
  }

  @DisplayName("should not automatically remove the last line of a template parameter")
  @ParameterizedTest
  @ValueSource(strings = {"{{A|b\n<nowiki/>\n}}", "{{A|b\n<nowiki/>\n|c}}"})
  void reportLastLineOfTemplateParameter(final String text) {
    Assertions.assertThat(analyze(text)).containsExactly(error(6, 16, false));
  }

  @DisplayName("should automatically remove another line of a template parameter")
  @Test
  void reportLineInTemplateParameter() {
    Assertions.assertThat(analyze("{{A|b\n<nowiki/>\nc}}")).containsExactly(error(6, 16, true));
  }

  @DisplayName("should not automatically remove lines outside of the main namespace")
  @Test
  void reportOutsideMainNamespace() {
    Assertions.assertThat(
            algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", "<nowiki/>")))
        .containsExactly(error(0, 9, false));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Page", text));
  }

  private static CheckError error(final String line, final boolean automatic) {
    return error(BEFORE.length(), BEFORE.length() + line.length() + 1, automatic);
  }

  private static CheckError error(final int begin, final int end, final boolean automatic) {
    return new CheckError(ALGORITHM, begin, end, List.of(new Replacement("", automatic)));
  }
}
