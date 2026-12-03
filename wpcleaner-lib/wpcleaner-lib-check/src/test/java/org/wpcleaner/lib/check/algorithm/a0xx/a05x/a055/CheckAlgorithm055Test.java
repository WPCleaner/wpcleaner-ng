package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a055;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm055Test {

  private static final int ALGORITHM = 55;
  private static final String TITLE = "Lyon";
  private static final String SMALL = "<small>";
  private static final String SMALL_END = "</small>";
  private static final String CLOSE_TAG = "Close tag";

  @Autowired private CheckAlgorithm055 algorithm;

  @DisplayName("should report doubled small tags, offering to remove the inner ones")
  @Test
  void reportDoubledTags() {
    // GIVEN
    final String text = "Texte <small><small>petit</small></small> fin";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int outerBegin = text.indexOf(SMALL);
    final int innerBegin = outerBegin + SMALL.length();
    final int innerEnd = text.indexOf(SMALL_END) + SMALL_END.length();
    Assertions.assertThat(errors)
        .containsExactly(
            error(outerBegin, innerBegin),
            new CheckError(
                ALGORITHM,
                innerBegin,
                innerEnd,
                List.of(new Replacement("petit", "Remove <small> tags", false))),
            error(innerEnd, innerEnd + SMALL_END.length()));
  }

  @DisplayName("should report small tags nested inside another one, reporting the outer one once")
  @Test
  void reportNestedTags() {
    // GIVEN
    final String text = "<small>a <small>b</small> c <small>d</small> e</small>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf(SMALL) + 1);
    final int thirdBegin = text.indexOf(SMALL, secondBegin + 1);
    final int lastEnd = text.lastIndexOf(SMALL_END);
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, SMALL.length()),
            error(secondBegin, text.indexOf(" c")),
            error(thirdBegin, text.indexOf(" e")),
            error(lastEnd, text.length()));
  }

  @DisplayName("should not offer to remove a nested tag that doesn't cover the outer one")
  @Test
  void reportNestedTagAtStart() {
    // GIVEN
    final String text = "<small><small>a</small> b</small>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int innerEnd = text.indexOf(" b");
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, SMALL.length()),
            error(SMALL.length(), innerEnd),
            error(text.lastIndexOf(SMALL_END), text.length()));
  }

  @DisplayName("should analyze tags normally after an end tag without start tag")
  @Test
  void reportEndTagOnce() {
    // GIVEN
    final String text = "a</small> <small>b</small>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(removal(1, false));
  }

  @DisplayName("should report nested unclosed tags, offering to replace them by an end tag")
  @Test
  void reportUnclosedTags() {
    // GIVEN
    final String text = "<small>a <small>b";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf(SMALL) + 1);
    Assertions.assertThat(errors)
        .containsExactly(
            error(0, SMALL.length()),
            error(
                secondBegin,
                secondBegin + SMALL.length(),
                new Replacement(SMALL_END, SMALL_END, false)));
  }

  @DisplayName("should report a complete tag inside an unclosed one, without replacement")
  @Test
  void reportCompleteTagInsideUnclosedTag() {
    // GIVEN
    final String text = "<small>a <small>b</small> c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf(SMALL) + 1);
    Assertions.assertThat(errors)
        .containsExactly(error(0, SMALL.length()), error(secondBegin, text.indexOf(" c")));
  }

  @DisplayName("should offer to close unclosed tags at the end of their table cell")
  @Test
  void closeInTableCell() {
    // GIVEN
    final String text = "{|\n| <small>a {{M|x\n}} \nb\n| <small>b || c\n|}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int firstBegin = text.indexOf(SMALL);
    final int secondBegin = text.indexOf(SMALL, firstBegin + 1);
    Assertions.assertThat(errors)
        .containsExactly(
            closing(text, firstBegin, text.indexOf(" \nb\n")),
            closing(text, secondBegin, text.indexOf(" ||")));
  }

  @DisplayName("should offer to close unclosed tags at the end of their template parameter")
  @Test
  void closeInTemplateParameter() {
    // GIVEN
    final String text = "{{M|<small>a|b=<small>c\n}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf(SMALL) + 1);
    Assertions.assertThat(errors)
        .containsExactly(
            closing(text, text.indexOf(SMALL), text.indexOf("|b=")),
            closing(text, secondBegin, text.indexOf("\n}}")));
  }

  @DisplayName("should offer to close unclosed tags at the end of their gallery line")
  @Test
  void closeInGallery() {
    // GIVEN
    final String text = "<gallery>\nA.jpg|<small>a\nB.jpg|<small>b\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf("B.jpg"));
    Assertions.assertThat(errors)
        .containsExactly(
            closing(text, text.indexOf(SMALL), text.indexOf("\nB.jpg")),
            closing(text, secondBegin, text.indexOf("\n</gallery>")));
  }

  @DisplayName("should not offer to close a tag in a gallery line with markup after")
  @Test
  void ignoreGalleryLineWithMarkup() {
    // GIVEN
    final String text =
        "<gallery>\nA.jpg|<small>a {{b}}\nB.jpg|<small>b|c\nC.jpg|<small>c <br />\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf("B.jpg"));
    final int thirdBegin = text.indexOf(SMALL, text.indexOf("C.jpg"));
    Assertions.assertThat(errors)
        .containsExactly(
            error(text.indexOf(SMALL), text.indexOf(SMALL) + SMALL.length()),
            error(
                secondBegin,
                secondBegin + SMALL.length(),
                new Replacement(SMALL_END, SMALL_END, false)),
            error(
                thirdBegin,
                thirdBegin + SMALL.length(),
                new Replacement(SMALL_END, SMALL_END, false)));
  }

  @DisplayName("should close tags before trailing breaks and references, except after punctuation")
  @Test
  void closeBeforeBreaksAndReferences() {
    // GIVEN
    final String text = "{{M|<small>a<ref name=\"x\" /><ref>r</ref> <br />|<small>b.<ref>r</ref>}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf(SMALL) + 1);
    Assertions.assertThat(errors)
        .containsExactly(
            closing(text, text.indexOf(SMALL), text.indexOf("<ref")),
            closing(text, secondBegin, text.indexOf("}}")));
  }

  @DisplayName("should not offer to close a tag before another small tag")
  @Test
  void ignoreEndAfterOtherSmallTag() {
    // GIVEN
    final String text = "{{M|<small>a <small>b</small> c}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf(SMALL) + 1);
    Assertions.assertThat(errors)
        .containsExactly(
            error(text.indexOf(SMALL), text.indexOf(SMALL) + SMALL.length()),
            error(secondBegin, text.indexOf(" c}}")));
  }

  @DisplayName("should not offer to close a tag when nothing would be inside")
  @Test
  void ignoreEmptyEnd() {
    // GIVEN
    final String text = "{{M|<small>a <small><br />}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf(SMALL, text.indexOf(SMALL) + 1);
    Assertions.assertThat(errors)
        .containsExactly(
            error(text.indexOf(SMALL), text.indexOf(SMALL) + SMALL.length()),
            error(
                secondBegin,
                secondBegin + SMALL.length(),
                new Replacement(SMALL_END, SMALL_END, false)));
  }

  @DisplayName(
      "should report end tags without start tag, removed automatically when alone in an item")
  @Test
  void reportEndTagsWithoutStartTag() {
    // GIVEN
    final String text =
        "Texte</small>\n* Item</small>\n* a</small>/b\n* small</small>\n{|\n| Cell</small>\n\n|-\n|}\n* Last</small>\n\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int firstBegin = text.indexOf(SMALL_END);
    final int secondBegin = text.indexOf(SMALL_END, firstBegin + 1);
    final int thirdBegin = text.indexOf(SMALL_END, secondBegin + 1);
    final int fourthBegin = text.indexOf(SMALL_END, thirdBegin + 1);
    final int fifthBegin = text.indexOf(SMALL_END, fourthBegin + 1);
    final int sixthBegin = text.indexOf(SMALL_END, fifthBegin + 1);
    Assertions.assertThat(errors)
        .containsExactly(
            removal(firstBegin, false),
            removal(secondBegin, true),
            removal(thirdBegin, false),
            removal(fourthBegin, false),
            removal(fifthBegin, true),
            removal(sixthBegin, true));
  }

  @DisplayName("should report self-closing small tags inside another small tag")
  @Test
  void reportSelfClosingTags() {
    // GIVEN
    final String text = "<small/> <small>a<small/>b</small> <small>c<small />";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int secondBegin = text.indexOf("<small/>", 1);
    final int fourthBegin = text.indexOf("<small />");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                secondBegin,
                secondBegin + "<small/>".length(),
                List.of(new Replacement("", false))),
            new CheckError(
                ALGORITHM,
                fourthBegin,
                text.length(),
                List.of(new Replacement(SMALL_END, false), new Replacement("", false))));
  }

  @DisplayName("should not report small tags in a user link on a file page")
  @Test
  void ignoreUserLinksOnFilePage() {
    // GIVEN
    final String text =
        "<small>Par [[User:X|<small>X</small>]] [[User talk:X|<small>d</small>]]</small>";

    // WHEN
    final List<CheckError> filePageErrors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("File:A.jpg", text));
    final List<CheckError> articleErrors = analyze(text);

    // THEN
    Assertions.assertThat(filePageErrors).isEmpty();
    Assertions.assertThat(articleErrors).hasSize(4);
  }

  @DisplayName("should not report small tags that are not nested, or outside articles")
  @Test
  void ignoreOtherTags() {
    // GIVEN
    final List<String> texts =
        List.of(
            "<small>a</small> <small>b</small>",
            "<small>a</small>",
            "<small>a<!-- <small>b</small> --></small>",
            "<small>a<nowiki><small>b</small></nowiki></small>",
            "<small>a <big>b</big></small>");

    // WHEN
    final List<CheckError> errors = texts.stream().flatMap(text -> analyze(text).stream()).toList();
    final List<CheckError> talkErrors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis(
                "User talk:Lyon", "<small><small>a</small></small>"));

    // THEN
    Assertions.assertThat(errors).isEmpty();
    Assertions.assertThat(talkErrors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(TITLE, text);
    return algorithm.analyze(analysis);
  }

  private static CheckError error(
      final int begin, final int end, final Replacement... replacements) {
    return new CheckError(ALGORITHM, begin, end, List.of(replacements));
  }

  private static CheckError closing(final String text, final int begin, final int end) {
    return error(
        begin, end, new Replacement(text.substring(begin, end) + SMALL_END, CLOSE_TAG, false));
  }

  private static CheckError removal(final int begin, final boolean automatic) {
    return error(begin, begin + SMALL_END.length(), new Replacement("", automatic));
  }
}
