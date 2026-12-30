package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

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
class CheckAlgorithm539Test {

  @Autowired private CheckAlgorithm539 algorithm;

  @CsvSource(
      delimiter = '@',
      quoteCharacter = '"',
      textBlock =
          """
          <center><big>x</center> </big>@<big>x</center> </big>@<center><big>x </big></center>
          <small><span>x</small></span>@<span>x</small></span>@<small><span>x</span></small>
          <big> <center>x</big></center>@<big> <center>x</big>@<center><big> x</big></center>
          [[a|<small>b]]</small>@<small>b]]</small>@[[a|<small>b</small>]]
          [https://a.org <small>b] </small>@<small>b] </small>@[https://a.org <small>b</small>]\\s
          [[File:a.png|<small>b]]</small>@<small>b]]</small>@[[File:a.png|<small>b</small>]]
          <center>''a</center>''@</center>''@<center>''a''</center>
          ''x <small>a''</small>@''</small>@''x <small>a</small>''
          ''<small>a''</small>@''<small>@<small>''a''</small>
          [[a|''b]]''@]]''@[[a|''b'']]
          [https://a.org ''b]''@]''@[https://a.org ''b'']
          ''[[a|b'']]@''[[a|@[[a|''b'']]
          """)
  @DisplayName("Fix misnested tags and quotes automatically")
  @ParameterizedTest
  void automaticFix(final String text, final String erroneous, final String fixed) {
    Assertions.assertThat(analyze(text))
        .singleElement()
        .satisfies(
            error -> {
              Assertions.assertThat(textOf(text, error)).isEqualTo(erroneous);
              Assertions.assertThat(error.replacements())
                  .singleElement()
                  .satisfies(
                      replacement -> {
                        Assertions.assertThat(replacement.automatic()).isTrue();
                        Assertions.assertThat(apply(text, error, replacement))
                            .isEqualTo(fixed.replace("\\s", " "));
                      });
            });
  }

  @DisplayName("Move the closing tag at the end of the list item")
  @Test
  void closingTagInListItem() {
    Assertions.assertThat(analyze("* <small>a\n</small>"))
        .containsExactly(
            new CheckError(539, 2, 19, List.of(new Replacement("<small>a</small>\n", true))));
  }

  @DisplayName("Label the swap of tags")
  @Test
  void labelOfSwappedTags() {
    Assertions.assertThat(analyze("<small><span>x</small></span>"))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::label)
        .containsExactly("<span>...</span></small>");
    Assertions.assertThat(analyze("<big> <center>x</big></center>"))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::label)
        .containsExactly("<center><big>...</big>");
  }

  @CsvSource(
      delimiter = '@',
      quoteCharacter = '"',
      textBlock =
          """
          <center>''a</center>'' ''b''@<center>''a''</center> ''b''
          <center>''a'</center>''@<center>''a'''</center>
          ''<span title='x'>a''</span>@<span title='x'>''a''</span>
          ''<small>'a''</small>@<small>'''a''</small>
          """)
  @DisplayName("Suggest moving quotes without doing it automatically when other quotes are around")
  @ParameterizedTest
  void manualFix(final String text, final String fixed) {
    Assertions.assertThat(analyze(text))
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .singleElement()
                    .satisfies(
                        replacement -> {
                          Assertions.assertThat(replacement.automatic()).isFalse();
                          Assertions.assertThat(apply(text, error, replacement)).isEqualTo(fixed);
                        }));
  }

  @DisplayName("Move quotes alone in a tag before the tag")
  @Test
  void quotesAloneInTag() {
    Assertions.assertThat(analyze("<small>''</small> a''"))
        .containsExactly(new CheckError(539, 0, 9, List.of(new Replacement("''<small>", true))));
  }

  @CsvSource(
      delimiter = '@',
      quoteCharacter = '"',
      textBlock =
          """
          <b><i>x</b></i>@<i>
          <center><big>x</center> y </big>@<big>
          <big> y <center>x</big></center>@<center>
          <b><small>x</b></small>@<small>
          <small>[[a|b</small>]]@<small>
          [[a|<small>b]] c </small>@<small>
          <center>''a</center> b''@''
          <center>x ''a</center> b''@''
          <center>x ''a</center>''@''
          <center>x ''</center>''@''
          <small><span>''a</span></small>''@''
          l'''X'' et l'''Y''@'' et l'''
          '''a ''b''' c''@''b'''
          ''a '''b'' c'''@'''b''
          ''a '''b'' c'' d'''@'''b''
          """)
  @DisplayName("Report without replacement")
  @ParameterizedTest
  void reportedOnly(final String text, final String erroneous) {
    Assertions.assertThat(analyze(text))
        .singleElement()
        .satisfies(
            error -> {
              Assertions.assertThat(textOf(text, error)).isEqualTo(erroneous);
              Assertions.assertThat(error.replacements()).isEmpty();
            });
  }

  @DisplayName("Report inline tags spanning several blocks")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "* <small>a\n* b</small>",
        "<small>a\n\nb</small>",
        "<small>\n* a\n* b\n</small>",
        "<small>Title:\n* a</small>",
        "{|\n|<small>Title:\n* a</small>\n|}",
      })
  void tagSpanningBlocks(final String text) {
    final int begin = text.indexOf("<small>");
    final int end = text.indexOf("</small>") + "</small>".length();
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(539, begin, end, List.of()));
  }

  @DisplayName("Ignore correct markup")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<small><span>x</span></small>",
        "<small>a\nb</small>",
        "<span\nstyle=\"x\">a</span>",
        "<span>a{{x|\n\ny}}b</span>",
        "<span>a{{x|\n* y}}b</span>",
        "<span>a<ref>\n\nc</ref>b</span>",
        "<span>a<ref>\n* c</ref>b</span>",
        "<span>a<!--\n\n-->b</span>",
        "* <span>a{{x|\ny}}b</span>",
        "* <span>a<ref>x\ny</ref></span>",
        "<div>\n* a\n\nb\n</div>",
        "; a : <span>b : c</span>",
        "; <span>a : b</span>",
        "''a '''b''' c''",
        "''a '''b'''''",
        "'''''a'' b'''",
        "'''''a''' b''",
        "'''a'''''b''",
        "l'''X'' a",
        "<center>\n{|\n| a\n|}\n</center>",
        "{|\n| <center>a\n|} b</center>",
        "{|\n| <center>a\n|-\n| b\n|}</center>",
        "{|\n|- <center>\n| b\n|}</center>",
        "{|\n| a\n<center>b</center>\n|}",
        "[[a|<code>]]</code>",
        "[[a|<small>b</small>]]",
        "<small>[[a|b]]</small>",
        "<center>''a''</center>",
        "<small>''a</small>",
        "[[a|<ref>b]]</ref>",
        "<!-- <b><i>x</b></i> -->",
        "<nowiki><b><i>x</b></i></nowiki>",
        "<source><b><i>x</b></i></source>",
        "<syntaxhighlight><small>''x</small>''</syntaxhighlight>",
      })
  void correctMarkup(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("Report each crossing of bold and italic")
  @Test
  void severalCrossingFormattings() {
    final String text = "'''a ''b''' c '''d'' e'''";
    Assertions.assertThat(analyze(text))
        .extracting(error -> textOf(text, error))
        .containsExactly("''b'''", "'''d''");
  }

  @CsvSource(
      delimiter = '@',
      quoteCharacter = '"',
      textBlock =
          """
          "{|
          | <center>a
          |}</center>"@"{|
          | <center>a</center>
          |}"
          "{|
          | a || <div>b

          |}

          </div>"@"{|
          | a || <div>b</div>

          |}

          "
          "{|
          |
          {|
          | <center>a
          |}
          </center>
          |}"@"{|
          |
          {|
          | <center>a</center>
          |}

          |}"
          """)
  @DisplayName("Suggest closing the tag before the end of the table")
  @ParameterizedTest
  void closingTagAfterTable(final String text, final String fixed) {
    Assertions.assertThat(analyze(text))
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .singleElement()
                    .satisfies(
                        replacement -> {
                          Assertions.assertThat(replacement.automatic()).isFalse();
                          Assertions.assertThat(apply(text, error, replacement)).isEqualTo(fixed);
                        }));
  }

  @DisplayName("Sort errors by position")
  @Test
  void sortedErrors() {
    Assertions.assertThat(analyze("<center>''a</center> b''\n\n<b><i>x</b></i>"))
        .extracting(CheckError::begin)
        .containsExactly(8, 29);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Title", text));
  }

  private static String textOf(final String text, final CheckError error) {
    return text.substring(error.begin(), error.end());
  }

  private static String apply(
      final String text, final CheckError error, final Replacement replacement) {
    return text.substring(0, error.begin()) + replacement.text() + text.substring(error.end());
  }
}
