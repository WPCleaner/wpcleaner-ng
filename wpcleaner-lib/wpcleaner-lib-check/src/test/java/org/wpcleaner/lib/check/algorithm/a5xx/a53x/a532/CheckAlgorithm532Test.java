package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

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
import org.wpcleaner.lib.check.Suggestion;

@CheckSpringBootTest
class CheckAlgorithm532Test {

  private static final int ALGORITHM = 532;

  @Autowired private CheckAlgorithm532 algorithm;

  @DisplayName("should report an unclosed tag without replacement in plain text")
  @Test
  void reportUnclosedTagInPlainText() {
    final String text = "a <b>bold c";

    Assertions.assertThat(analyze(text)).containsExactly(error(2, 5));
  }

  @DisplayName("should report an unclosed tt tag")
  @Test
  void reportUnclosedTt() {
    final String text = "a <tt>b";

    Assertions.assertThat(analyze(text)).containsExactly(error(2, 6));
  }

  @DisplayName("should report each unclosed tag")
  @Test
  void reportEachUnclosedTag() {
    final String text = "<div>a <span>b";

    Assertions.assertThat(analyze(text)).containsExactly(error(0, 5), error(7, 13));
  }

  @DisplayName("should not report tags having an end tag")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a <b>bold</b> c",
        "<div>a <div>b</div> c</div>",
        "a <b>b <i>c</i> d</b>",
        "a <b/>b",
      })
  void ignoreClosedTags(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should not report void tags, other tags, nowiki, comments and pre")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a <br> b <hr> c",
        "a <a>b",
        "a <b> </b>",
        "a <nowiki><b>c</nowiki>",
        "a <!-- <i> --> b",
        "a <pre><b>c</pre>",
      })
  void ignoreOtherContents(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should close a span having only an id attribute")
  @Test
  void closeTagWithIdOnly() {
    final String text = "<span id=\"x\">a";

    Assertions.assertThat(analyze(text))
        .containsExactly(error(0, text.indexOf('>') + 1, automatic("<span id=\"x\"></span>")));
  }

  @DisplayName("should not use the id rule when other attributes are present")
  @Test
  void ignoreIdRuleWithOtherAttributes() {
    final String text = "<span id=\"x\" class=\"y\">a";

    Assertions.assertThat(analyze(text)).containsExactly(error(0, text.indexOf('>') + 1));
  }

  @DisplayName("should close a span at the beginning of a link text")
  @Test
  void closeSpanAtBeginOfLinkText() {
    final String text = "[[A|<span>text]] b";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<span>"),
                text.indexOf("]]"),
                automatic("<span>text</span>", "<span>...</span>")));
  }

  @DisplayName("should not suggest a replacement for a span in the middle of a link text")
  @Test
  void ignoreSpanInMiddleOfLinkText() {
    final String text = "[[A|x <span>text]] b";

    Assertions.assertThat(analyze(text))
        .containsExactly(error(text.indexOf("<span>"), text.indexOf("<span>") + 6));
  }

  @DisplayName("should close a small tag in an image description")
  @Test
  void closeSmallInImageDescription() {
    final String text = "[[File:A.png|thumb|<small>cap]] b";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<small>"),
                text.indexOf("]]"),
                automatic("<small>cap</small>", "<small>...</small>")));
  }

  @DisplayName("should delete an alone tag in an image description")
  @Test
  void deleteAloneTagInImageDescription() {
    final String text = "[[File:A.png|thumb|<small>]]";

    Assertions.assertThat(analyze(text))
        .containsExactly(error(text.indexOf("<small>"), text.indexOf("]]"), automatic("")));
  }

  @DisplayName("should propose to delete or close an alone tag after text")
  @Test
  void proposeDeleteOrCloseAloneTagAfterText() {
    final String text = "[[File:A.png|thumb|text <small>]]";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<small>"),
                text.indexOf("]]"),
                manual(""),
                manual("<small></small>")));
  }

  @DisplayName("should close a small tag in a table cell")
  @Test
  void closeSmallInTableCell() {
    final String text = "{|\n| <small>cell\n| other\n|}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<small>"),
                text.indexOf("\n| other"),
                automatic("<small>cell</small>", "<small>...</small>")));
  }

  @DisplayName("should close a div in a table cell containing balanced formatting")
  @Test
  void closeDivInTableCellWithFormatting() {
    final String text = "{|\n| <div>cell ''it'' x\n|}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<div>"),
                text.indexOf("\n|}"),
                automatic("<div>cell ''it'' x</div>", "<div>...</div>")));
  }

  @DisplayName("should not close automatically a tag followed by unbalanced formatting")
  @Test
  void closeManuallyWithUnbalancedFormatting() {
    final String text = "{|\n| <div>cell ''it x\n|}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<div>"),
                text.indexOf("\n|}"),
                manual("<div>cell ''it x</div>", "<div>...</div>")));
  }

  @DisplayName("should delete an alone tag in a table cell")
  @Test
  void deleteAloneTagInTableCell() {
    final String text = "{|\n| <small>\n| other\n|}";

    Assertions.assertThat(analyze(text))
        .containsExactly(error(text.indexOf("<small>"), text.indexOf("\n| other"), automatic("")));
  }

  @DisplayName("should propose to delete or close an alone tag after text in a table cell")
  @Test
  void proposeDeleteOrCloseAloneTagInTableCell() {
    final String text = "{|\n| a <small>\n| other\n|}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<small>"),
                text.indexOf("\n| other"),
                manual(""),
                manual("<small></small>")));
  }

  @DisplayName("should propose without automatic fix to close a small tag in a list item")
  @Test
  void closeSmallInListItem() {
    final String text = "* <small>item\n* two";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<small>"),
                text.indexOf("\n* two"),
                manual("<small>item</small>", "<small>...</small>")));
  }

  @DisplayName("should close a small tag in a template parameter")
  @Test
  void closeSmallInTemplateParameter() {
    final String text = "{{T|a=<small>val|b=c}}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<small>"),
                text.indexOf("|b=c"),
                automatic("<small>val</small>", "<small>...</small>")));
  }

  @DisplayName("should not close automatically in a template having a stray end tag")
  @Test
  void closeManuallyInTemplateWithStrayEndTag() {
    final String text = "{{T|a=</small>|b=<small>val|c=d}}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<small>"),
                text.indexOf("|c=d"),
                manual("<small>val</small>", "<small>...</small>")));
  }

  @DisplayName("should not suggest a replacement for an alone tag in a template parameter")
  @Test
  void ignoreAloneTagInTemplateParameter() {
    final String text = "{{T|a=<small>|b=c}}";

    Assertions.assertThat(analyze(text))
        .containsExactly(error(text.indexOf("<small>"), text.indexOf("|b=c")));
  }

  @DisplayName("should close a heading tag repeated on the line")
  @Test
  void closeRepeatedHeadingTag() {
    final String text = "<h2>Title <h2>\ntext";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(0, 4),
            error(0, text.indexOf("\ntext"), automatic("<h2>Title </h2>", "<h2>...</h2>")));
  }

  @DisplayName("should replace a repeated tag by its end tag")
  @Test
  void replaceRepeatedTagByEndTag() {
    final String text = "a <u>b <u>c";

    Assertions.assertThat(analyze(text))
        .containsExactly(error(2, 5), error(7, 10, automatic("</u>")));
  }

  @DisplayName("should not replace automatically a repeated tag with a third one on the line")
  @Test
  void replaceRepeatedTagManually() {
    final String text = "a <u>b <u>c <u>d";

    Assertions.assertThat(analyze(text))
        .containsExactly(error(2, 5), error(7, 10, manual("</u>")), error(12, 15, manual("</u>")));
  }

  @DisplayName("should not replace a repeated tag separated by a new line")
  @Test
  void ignoreRepeatedTagOnAnotherLine() {
    final String text = "a <u>b\nc <u>d";

    Assertions.assertThat(analyze(text)).containsExactly(error(2, 5), error(9, 12));
  }

  @DisplayName("should not replace a repeated tag in the template namespace")
  @Test
  void ignoreRepeatedTagInTemplateNamespace() {
    final String text = "a <u>b <u>c";

    Assertions.assertThat(analyze("Template:Test", text))
        .containsExactly(error(2, 5), error(7, 10));
  }

  @DisplayName("should not replace a repeated tag of another type")
  @Test
  void ignoreRepeatedTagOfOtherType() {
    final String text = "a <b>b <b>c";

    Assertions.assertThat(analyze(text)).containsExactly(error(2, 5), error(7, 10));
  }

  @DisplayName("should not close automatically when the same tag is used in the area")
  @Test
  void closeManuallyWhenSameTagInArea() {
    final String text = "{|\n| <small>a <small>b</small> c\n|}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<small>"),
                text.indexOf("\n|}"),
                manual("<small>a <small>b</small> c</small>", "<small>...</small>")));
  }

  @DisplayName("should end the area before a self-closing tag of the same name")
  @Test
  void closeBeforeSelfClosingSameTag() {
    final String text = "{|\n| <span>a <span/> b\n|}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                text.indexOf("<span>"),
                text.indexOf("<span/>") + 7,
                manual("<span>a </span>", "<span>...</span>")));
  }

  @DisplayName("should close a previous tag of the same name instead of the last one")
  @Test
  void closePreviousTagOfSameName() {
    final String text = "{|\n| <small>a <small>\n|}";

    Assertions.assertThat(analyze(text))
        .contains(
            error(
                text.indexOf("<small>"),
                text.lastIndexOf("<small>") + 7,
                automatic("<small>a </small>", "<small>...</small>")));
  }

  @DisplayName("should not close automatically when several previous tags are unclosed")
  @Test
  void closeManuallyWithSeveralPreviousTags() {
    final String text = "{|\n| <small>a <small>b <small>\n|}";

    Assertions.assertThat(analyze(text))
        .contains(
            error(
                text.indexOf("<small>"),
                text.lastIndexOf("<small>") + 7,
                manual("<small>a <small>b </small>", "<small>a <small>...</small>")));
  }

  @DisplayName("should not replace automatically a repeated tag having parameters")
  @Test
  void replaceRepeatedTagWithParametersManually() {
    final String text = "a <u>b <u class=\"x\">c";

    Assertions.assertThat(analyze(text))
        .containsExactly(error(2, 5), error(7, text.indexOf('>', 7) + 1, manual("</u>")));
  }

  private List<CheckError> analyze(final String text) {
    return analyze("Paris", text);
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError error(final int begin, final int end, final Suggestion... suggestions) {
    return new CheckError(ALGORITHM, begin, end, List.of(suggestions));
  }

  private static Replacement automatic(final String text) {
    return new Replacement(text, true);
  }

  private static Replacement automatic(final String text, final String label) {
    return new Replacement(text, label, true);
  }

  private static Replacement manual(final String text) {
    return new Replacement(text, false);
  }

  private static Replacement manual(final String text, final String label) {
    return new Replacement(text, label, false);
  }
}
