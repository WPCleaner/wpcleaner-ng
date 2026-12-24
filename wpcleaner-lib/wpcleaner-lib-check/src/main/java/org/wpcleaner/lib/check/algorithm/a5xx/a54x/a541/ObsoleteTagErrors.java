package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

record ObsoleteTagErrors(PageAnalysis analysis, ReplacementTemplates templates) {

  private static final String ELIDED_CONTENT = "...";
  private static final String MONOSPACE_FONT = "font-family: monospace";

  CheckError of(final CompleteTagElement tag) {
    if (tag.is(HtmlTagType.CENTER)) {
      return new CenterSuggestions(analysis, templates.center()).toError(tag);
    }
    if (tag.is(HtmlTagType.FONT)) {
      return new FontSuggestions(analysis).toError(tag);
    }
    final TagRewriting rewriting = new TagRewriting(analysis.getText(), tag);
    return new CheckError(
        CheckAlgorithm541.ALGORITHM_NUMBER,
        tag.begin(),
        tag.end(),
        tag.is(HtmlTagType.STRIKE) ? strikeReplacements(rewriting) : ttReplacements(rewriting));
  }

  private List<Replacement> strikeReplacements(final TagRewriting rewriting) {
    return Stream.concat(
            Stream.of(
                renaming(rewriting, HtmlTagType.DEL, GT._T("for marking an edit")),
                renaming(rewriting, HtmlTagType.S, GT._T("for anything else"))),
            templateReplacements(rewriting, templates.strike()))
        .toList();
  }

  private List<Replacement> ttReplacements(final TagRewriting rewriting) {
    final String span = HtmlTagType.SPAN.getNormalizedName();
    return Stream.of(
            Stream.of(
                renaming(rewriting, HtmlTagType.CODE, GT._T("preferred for source code")),
                renaming(rewriting, HtmlTagType.KBD, GT._T("preferred for user input")),
                renaming(rewriting, HtmlTagType.VAR, GT._T("preferred for variables")),
                renaming(
                    rewriting,
                    HtmlTagType.SAMP,
                    GT._T("preferred for output, function and tag names, etc."))),
            templateReplacements(rewriting, templates.tt()),
            Stream.of(
                new Replacement(
                    rewriting.styled(
                        span, List.of(MONOSPACE_FONT), rewriting.tag().startTag().attributes()),
                    label(
                        TagRewriting.startTag(span, MONOSPACE_FONT + ";"),
                        span,
                        GT._T("preferred for everything else")),
                    false)))
        .flatMap(replacements -> replacements)
        .toList();
  }

  private static Stream<Replacement> templateReplacements(
      final TagRewriting rewriting, final List<ReplacementTemplate> replacementTemplates) {
    return replacementTemplates.stream()
        .map(template -> template.replacement(rewriting.content(), false));
  }

  private static Replacement renaming(
      final TagRewriting rewriting, final HtmlTagType type, final String comment) {
    final String name = type.getNormalizedName();
    return new Replacement(
        rewriting.renamed(name), label(TagRewriting.startTag(name, ""), name, comment), false);
  }

  private static String label(final String startTag, final String name, final String comment) {
    return startTag + ELIDED_CONTENT + TagRewriting.endTag(name) + " (" + comment + ")";
  }
}
