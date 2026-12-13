package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a085;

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
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm085Test {

  private static final int ALGORITHM = 85;
  private static final Replacement DELETE = new Replacement("", true);
  private static final Replacement MANUAL_DELETE = new Replacement("", false);

  @Autowired private CheckAlgorithm085 algorithm;

  @DisplayName("should report an empty tag with an automatic deletion")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a<center></center>b",
        "a<div></div>b",
        "a<span></span>b",
        "a<sup></sup>b",
        "a<gallery></gallery>b",
        "a<DIV></Div>b"
      })
  void reportEmptyTag(final String text) {
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(ALGORITHM, 1, text.length() - 1, List.of(DELETE)));
  }

  @DisplayName("should report a tag containing only whitespace, keeping the whitespace first")
  @Test
  void reportBlankTag() {
    Assertions.assertThat(analyze("a<div> \t</div>b"))
        .containsExactly(
            new CheckError(ALGORITHM, 1, 14, List.of(new Replacement(" \t", true), MANUAL_DELETE)));
  }

  @DisplayName("should report a tag containing only encoded spaces")
  @Test
  void reportEncodedSpace() {
    Assertions.assertThat(analyze("a<sup>&#x20;</sup>b"))
        .containsExactly(
            new CheckError(
                ALGORITHM, 1, 18, List.of(new Replacement("&#x20;", true), MANUAL_DELETE)));
  }

  @DisplayName("should report a tag containing only no-break spaces as a false positive")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a<span style=\"background-color:Gold\">\u00A0\u00A0</span>b",
        "a<span style=\"background-color:Gold\">&nbsp;</span>b",
        "a<span style=\"background-color:Gold\">&nbsp; <!-- b --></span>c"
      })
  void reportNoBreakSpaceAsFalsePositive(final String text) {
    Assertions.assertThat(analyze(text))
        .containsExactly(
            new CheckError(
                ALGORITHM,
                1,
                text.length() - 1,
                CheckErrorStatus.FALSE_POSITIVE,
                List.of(),
                List.of()));
  }

  @DisplayName("should report a tag with attributes between escaped quotes")
  @Test
  void reportTagWithEscapedQuotes() {
    final String text = "a<div style=\\\"text-align: center;\\\" class=\\\"ng-scope\\\"></div>b";
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(ALGORITHM, 1, text.length() - 1, List.of(MANUAL_DELETE)));
  }

  @DisplayName("should report a tag containing only comments without automatic replacement")
  @Test
  void reportCommentedTag() {
    Assertions.assertThat(analyze("a<span> <!-- b --></span>c"))
        .containsExactly(
            new CheckError(
                ALGORITHM, 1, 25, List.of(new Replacement(" <!-- b -->", false), MANUAL_DELETE)));
  }

  @DisplayName("should strip the content of a tag alone on its line")
  @Test
  void reportTagAloneOnLine() {
    Assertions.assertThat(analyze("a\n<div> </div>\nb"))
        .containsExactly(new CheckError(ALGORITHM, 2, 14, List.of(DELETE)));
  }

  @DisplayName("should keep the content of a tag followed by text on its line")
  @Test
  void reportTagFollowedByText() {
    Assertions.assertThat(analyze("a\n\n<div> </div>b"))
        .containsExactly(
            new CheckError(ALGORITHM, 3, 15, List.of(new Replacement(" ", true), MANUAL_DELETE)));
  }

  @DisplayName("should extend the error to the extra line breaks around the tag")
  @Test
  void reportTagBetweenEmptyLines() {
    Assertions.assertThat(analyze("a\n\n<div></div>\n\nb"))
        .containsExactly(new CheckError(ALGORITHM, 1, 14, List.of(DELETE)));
  }

  @DisplayName("should not extend the error beyond a line with spaces")
  @Test
  void reportTagAfterLineWithSpaces() {
    Assertions.assertThat(analyze("a\n \n<div></div>\n\nb"))
        .containsExactly(new CheckError(ALGORITHM, 3, 15, List.of(DELETE)));
  }

  @DisplayName("should extend the error to the line breaks at the start of the page")
  @Test
  void reportTagAfterLineBreaksAtPageStart() {
    Assertions.assertThat(analyze("\n\n<div></div>\nb"))
        .containsExactly(new CheckError(ALGORITHM, 0, 14, List.of(DELETE)));
  }

  @DisplayName("should extend the error to the line break after a tag at the start of the page")
  @Test
  void reportTagAtPageStart() {
    Assertions.assertThat(analyze("<div></div>\n\nb"))
        .containsExactly(new CheckError(ALGORITHM, 0, 13, List.of(DELETE)));
  }

  @DisplayName(
      "should strip the content of a tag at the end of the page without extending the error")
  @Test
  void reportTagAtPageEnd() {
    Assertions.assertThat(analyze("a\n<div> </div>"))
        .containsExactly(new CheckError(ALGORITHM, 2, 14, List.of(DELETE)));
  }

  @DisplayName("should not report tags with content, other tags, or ignored attributes")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a<div>b</div>c",
        "a<span>{{b}}</span>c",
        "a<div><br></div>c",
        "a<div><span>b</span></div>c",
        "a<sup><!-- b -->c</sup>d",
        "a<p></p>b",
        "a<small></small>b",
        "a<nowiki><div></div></nowiki>b",
        "a<!-- <div></div> -->b",
        "a<div/>b",
        "a<div>b",
        "a<span class=\"b anchor\"></span>c",
        "a<span id=\"b\" class=\"anchor\"></span>c",
        "a<div id=\"b\"></div>c",
        "a<div style=\"color: red; clear: both\"></div>c",
        "a<div class=\"b\" style=\"CLEAR:left\"></div>c"
      })
  void ignoreTag(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should not delete automatically a tag with attributes")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "a<div class=\"b\"></div>c",
        "a<div id=\"b\" class=\"c\"></div>c",
        "a<div style=\"color: red\"></div>c",
        "a<span class=\"b\"></span>c",
        "a<span id=\"b\" contenteditable></span>c",
        "a<sup class=\"b\"></sup>c",
        "a<center id=\"b\"></center>c"
      })
  void reportTagWithAttributes(final String text) {
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(ALGORITHM, 1, text.length() - 1, List.of(MANUAL_DELETE)));
  }

  @DisplayName("should delete automatically a span with only a contenteditable attribute")
  @Test
  void reportContentEditableSpan() {
    Assertions.assertThat(analyze("a<span contenteditable></span>b"))
        .containsExactly(new CheckError(ALGORITHM, 1, 30, List.of(DELETE)));
  }

  @DisplayName("should not delete automatically include tags")
  @ParameterizedTest
  @ValueSource(strings = {"a<noinclude></noinclude>b", "a<includeonly></includeonly>b"})
  void reportIncludeTag(final String text) {
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(ALGORITHM, 1, text.length() - 1, List.of(MANUAL_DELETE)));
  }

  @DisplayName("should not delete automatically a tag between two identical brackets")
  @ParameterizedTest
  @ValueSource(strings = {"a[<span></span>[b", "a}<span></span>}b"})
  void reportTagBetweenBrackets(final String text) {
    Assertions.assertThat(analyze(text))
        .containsExactly(new CheckError(ALGORITHM, 2, text.length() - 2, List.of(MANUAL_DELETE)));
  }

  @DisplayName("should delete automatically a tag between an opening and a closing bracket")
  @Test
  void reportTagBetweenDifferentBrackets() {
    Assertions.assertThat(analyze("a[<span></span>]b"))
        .containsExactly(new CheckError(ALGORITHM, 2, 15, List.of(DELETE)));
  }

  @DisplayName("should not delete automatically outside the main namespace")
  @Test
  void reportOutsideMainNamespace() {
    Assertions.assertThat(
            algorithm.analyze(
                PageAnalysisTestFactory.createPageAnalysis("Modèle:Paris", "a<div></div>b")))
        .containsExactly(new CheckError(ALGORITHM, 1, 12, List.of(MANUAL_DELETE)));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }
}
