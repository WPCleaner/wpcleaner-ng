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
          [[File:a.png|thumb|alt=a|''b '''c'' d''']]@'''c''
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
        "{|\n| <small>a\nb</small>\n|}",
        "{|\n| <small>a\n\nb</small>\n|}",
        "{|\n|\n<small>a\n\nb</small>\n|}",
        "{|\n| <small>a\n<div>b</div>\n</small>\n|}",
        "{|\n| <small>a\n b</small>\n|}",
        "{|\n| <small>[[a|b\nc]]\nd</small>\n|}",
        "<small>a\n b</small>",
        "== <small>a ==\nb</small>",
        "<div>\n<small>a\n\nb</small>\n</div>",
        "<div><small>a\nb</small>\n</div>",
        "<small>a\n<div>b</div>\n</small>",
        "<small>\n<references />\n</small>",
        "{{x|a=\n* <small>b}} c</small>",
      })
  void tagSpanningBlocks(final String text) {
    final int begin = text.indexOf("<small>");
    final int end = text.indexOf("</small>") + "</small>".length();
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(539, begin, end, List.of()));
  }

  @DisplayName("Report other formatting tags spanning several blocks")
  @ParameterizedTest
  @ValueSource(
      strings = {"b", "big", "code", "em", "font", "i", "s", "strike", "strong", "tt", "u"})
  void formattingTagSpanningBlocks(final String tag) {
    final String text = "<%s>a\n\nb</%s>".formatted(tag, tag);
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(539, 0, text.length(), List.of()));
  }

  @DisplayName("Move the closing tag at the end of the first line of the table cell")
  @Test
  void closingTagInTableCell() {
    Assertions.assertThat(analyze("{|\n| <small>a\n</small>\n|}"))
        .containsExactly(
            new CheckError(539, 5, 22, List.of(new Replacement("<small>a</small>\n", true))));
  }

  @DisplayName("Move the closing tag at the end of the line of a block tag")
  @Test
  void closingTagAfterBlockTag() {
    Assertions.assertThat(analyze("<small><div>a</div>\n</small>"))
        .containsExactly(
            new CheckError(
                539, 0, 28, List.of(new Replacement("<small><div>a</div></small>\n", true))));
  }

  @DisplayName("Report formatting tags mixing blocks and text")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<small><div>a</div>b</small>",
        "<small>b<div>a</div></small>",
        "<small><div id=\"a\"></div> b</small>",
        "<small><center>a</center><br></small>",
        "<small>a <div>b\nc</div></small>",
        "<small>a\nb <div>c</div></small>",
        "<small><div>a</div><ref>x</ref></small>",
        "<small>a <references /></small>",
        "<small><references />\n</small>",
        "<small><gallery>\nFile:a.png\n</gallery> a</small>",
        "<small><syntaxhighlight lang=\"c\">a</syntaxhighlight> b</small>",
        "<small>[[File:a.png|thumb]] a</small>",
        "<small>[[File:a.png|right]] a</small>",
        "<code>a <p>b</p></code>",
        "<b>a <div>b</div></b>",
        "<small>a [[b]] <h2>c</h2></small>",
      })
  void tagMixingBlocksAndText(final String text) {
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(539, 0, text.length(), List.of()));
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
        "{|\n| a\n<small>b\nc</small>\n|}",
        "{|\n| <small>a\nb\n<div>c</div></small>\n|}",
        "{|\n| <small>a\n| b\nc</small>\n|}",
        "{|\n|+ <small>a\nb</small>\n| c\n|}",
        "{|\n| <span>a\nb</span>\n|}",
        "{|\n| <small>[[a|b\nc]]</small>\n|}",
        "* <small>[[a|b\nc]]</small>",
        "<small>[[a|b\n\nc]]</small>",
        "[[File:a.png|thumb|alt=l'''X'' a|l'''X'' a]]",
        "<center><small>a\nb\nc</small></center>",
        "<div>\n<small>a\nb</small>\n</div>",
        "<div><small>a\n\nb</small></div>",
        "{{x|\na=<small>b\n\nc</small>\n}}",
        "{{x|<small>a\n\nb</small>}}",
        "<ref><small>a\nb</small></ref>",
        " <span>a</span>\n b",
        "<li><small>a\nb</small></li>",
        "<code><nowiki>a\n\nb</nowiki></code>",
        "<small><div>a</div></small>",
        "x <small><div>a</div></small> y",
        "<small> <div>a</div></small>",
        "<small>''<div>a</div>''</small>",
        "<small><i><div>a</div></i></small>",
        "<small><div>a</div>\n<div>b</div></small>",
        "<small><div>a</div>[[Category:A]]</small>",
        "<small><div>a</div><!-- b --></small>",
        "<small><references /></small>",
        "<div><small>a <div>b</div></small></div>",
        "<span><small>a <div>b</div></small></span>",
        "* <small>a <div>b</div></small>",
        "{|\n| <small>a <div>b</div></small>\n|}",
        "<small>[[File:a.png|20px]] a</small>",
        "<small>[[File:a.png|frameless]] a</small>",
        "<small>[[File:a.png|thumb]]</small>",
        "<small><syntaxhighlight lang=\"c\" inline>a</syntaxhighlight> b</small>",
        "<small><span><div>a</div></span> b</small>",
        "<sup>a <div>b</div></sup>",
        "{{x|<small>a <div>b</div></small>}}",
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
