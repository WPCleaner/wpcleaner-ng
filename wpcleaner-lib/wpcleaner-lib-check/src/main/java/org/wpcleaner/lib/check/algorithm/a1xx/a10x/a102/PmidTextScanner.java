package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.Innermost;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextAreas;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextSeparator;

final class PmidTextScanner {

  private static final String INCORRECT_PREFIX = "pmid";
  private static final String PREFIX_FIRST_CHARACTERS = "Pp";

  private final PageAnalysis analysis;
  private final String text;
  private final IdentifierTextAreas areas;
  private final List<PmidElement> pmids;

  PmidTextScanner(final PageAnalysis analysis, final List<PmidElement> templatePmids) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.areas = new IdentifierTextAreas(analysis);
    this.pmids = new ArrayList<>(templatePmids);
  }

  List<PmidElement> scan() {
    int index = 0;
    while (index < text.length() - 1) {
      index = scanAt(index);
    }
    return List.copyOf(pmids);
  }

  private int scanAt(final int index) {
    final Optional<Integer> skippedEnd = areas.findSkippedEnd(index);
    if (skippedEnd.isPresent()) {
      return skippedEnd.get();
    }
    if (PREFIX_FIRST_CHARACTERS.indexOf(text.charAt(index)) < 0) {
      return index + 1;
    }
    return findPrefix(index).map(prefix -> scanPrefix(index, prefix)).orElse(index + 1);
  }

  private Optional<PmidPrefix> findPrefix(final int index) {
    if (text.startsWith(PmidElement.PREFIX, index)) {
      return Optional.of(new PmidPrefix(PmidElement.PREFIX, true));
    }
    if (text.regionMatches(true, index, INCORRECT_PREFIX, 0, INCORRECT_PREFIX.length())) {
      return Optional.of(new PmidPrefix(INCORRECT_PREFIX, false));
    }
    return Optional.empty();
  }

  private int scanPrefix(final int prefixBegin, final PmidPrefix prefix) {
    if (pmids.stream().anyMatch(pmid -> pmid.begin() <= prefixBegin && prefixBegin < pmid.end())) {
      return prefixBegin + 1;
    }
    final Optional<Integer> nameEnd = areas.findSkippedNameEnd(prefixBegin);
    if (nameEnd.isPresent()) {
      return nameEnd.get();
    }
    final boolean inParameterName =
        Innermost.find(analysis.getTemplates(), prefixBegin)
            .flatMap(template -> findParameter(template, prefixBegin))
            .filter(parameter -> parameter.valueBegin(text) >= prefixBegin)
            .isPresent();
    if (inParameterName) {
      return prefixBegin + prefix.text().length();
    }
    final boolean valid =
        Innermost.find(analysis.getExternalLinks(), prefixBegin)
            .map(link -> isInLinkText(link, prefixBegin))
            .orElse(true);
    return scanNumber(prefixBegin, prefix, valid);
  }

  private static Optional<IdentifierTemplateParameter> findParameter(
      final TemplateElement template, final int index) {
    return IdentifierTemplateParameter.of(template).stream()
        .filter(
            candidate ->
                candidate.parameter().begin() <= index && index < candidate.parameter().end())
        .findFirst();
  }

  private static boolean isInLinkText(final ExternalLinkElement link, final int index) {
    final String linkText = link.text();
    return link.bracketed() && linkText != null && index >= link.end() - 1 - linkText.length();
  }

  private int scanNumber(final int prefixBegin, final PmidPrefix prefix, final boolean valid) {
    final int prefixEnd = prefixBegin + prefix.text().length();
    final int linkBegin = prefixBegin - IdentifierTextSeparator.INTERNAL_LINK_BEGIN.length();
    final boolean inInternalLink =
        linkBegin >= 0 && text.startsWith(IdentifierTextSeparator.INTERNAL_LINK_BEGIN, linkBegin);
    final int begin = inInternalLink ? linkBegin : prefixBegin;
    final int separatorBegin =
        inInternalLink && isInternalLinkEnd(prefixEnd)
            ? prefixEnd + IdentifierTextSeparator.INTERNAL_LINK_END.length()
            : prefixEnd;
    final IdentifierTextSeparator separator =
        IdentifierTextSeparator.scan(analysis, separatorBegin, PmidElement.INCORRECT_CHARACTERS);
    final PmidTextNumber number =
        PmidTextNumber.scan(
            text, separator.end(), prefix.correct() && separator.correct() && !inInternalLink);
    if (number.isEmpty()) {
      if (text.startsWith(prefix.text(), number.end())) {
        pmids.add(new PmidElement(begin, number.end(), "", valid, false, null));
      }
      return number.end();
    }
    final int end = separator.extendEnd(text, begin, number.numberEnd());
    pmids.add(
        new PmidElement(
            begin,
            end,
            text.substring(number.numberBegin(), number.numberEnd()),
            valid,
            number.correct(),
            null));
    return end;
  }

  private boolean isInternalLinkEnd(final int index) {
    return index + IdentifierTextSeparator.INTERNAL_LINK_END.length() < text.length()
        && text.startsWith(IdentifierTextSeparator.INTERNAL_LINK_END, index);
  }

  private record PmidPrefix(String text, boolean correct) {}
}
