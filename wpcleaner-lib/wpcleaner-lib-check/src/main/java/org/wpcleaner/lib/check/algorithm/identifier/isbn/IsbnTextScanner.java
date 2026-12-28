package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.Innermost;
import org.wpcleaner.lib.check.algorithm.NextCharacterFinder;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextAreas;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierValues;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

final class IsbnTextScanner {

  private static final String PREFIX = "ISBN";
  private static final List<String> INCORRECT_PREFIXES = List.of("ISNB", "isbn");
  private static final List<String> EAN_PREFIXES = List.of("EAN-13", "EAN13", "EAN");
  private static final String EAN_FIRST_CHARACTERS = "Ee";
  private static final String PREFIX_FIRST_CHARACTERS = "Ii" + EAN_FIRST_CHARACTERS;
  private static final List<String> NUMBER_PREFIXES = List.of("10-", "13-");
  private static final String ANCHOR_LINK = "[[ISBN#";

  private final PageAnalysis analysis;
  private final String text;
  private final IdentifierTextAreas areas;
  private final List<IgnoredIdentifierTemplate> ignoredIncorrectTemplates;
  private final List<IsbnElement> isbns;
  private final boolean checkEan;
  private final IsbnRanges ranges;

  IsbnTextScanner(
      final PageAnalysis analysis,
      final List<IgnoredIdentifierTemplate> ignoredIncorrectTemplates,
      final List<IsbnElement> templateIsbns,
      final boolean checkEan,
      final IsbnRanges ranges) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.areas = new IdentifierTextAreas(analysis);
    this.ignoredIncorrectTemplates = List.copyOf(ignoredIncorrectTemplates);
    this.isbns = new ArrayList<>(templateIsbns);
    this.checkEan = checkEan;
    this.ranges = ranges;
  }

  List<IsbnElement> scan() {
    final NextCharacterFinder skippedAreaCandidates =
        new NextCharacterFinder(text, IdentifierTextAreas.SKIPPED_AREA_FIRST_CHARACTERS);
    final NextCharacterFinder prefixCandidates =
        new NextCharacterFinder(text, PREFIX_FIRST_CHARACTERS);
    int index = 0;
    int prefixBegin = findNextPrefixBegin(prefixCandidates, index);
    while (prefixBegin < text.length() - 1) {
      final int skippedAreaBegin = skippedAreaCandidates.next(index);
      index =
          skippedAreaBegin < prefixBegin
              ? areas.findSkippedEnd(skippedAreaBegin).orElse(skippedAreaBegin + 1)
              : scanAt(prefixBegin);
      if (prefixBegin < index) {
        prefixBegin = findNextPrefixBegin(prefixCandidates, index);
      }
    }
    return List.copyOf(isbns);
  }

  private int findNextPrefixBegin(final NextCharacterFinder prefixCandidates, final int from) {
    int candidate = prefixCandidates.next(from);
    while (candidate < text.length() && findPrefix(candidate).isEmpty()) {
      candidate = prefixCandidates.next(candidate + 1);
    }
    return candidate;
  }

  private int scanAt(final int index) {
    return findPrefix(index).map(prefix -> scanPrefix(index, prefix)).orElse(index + 1);
  }

  private Optional<IsbnPrefix> findPrefix(final int index) {
    if (EAN_FIRST_CHARACTERS.indexOf(text.charAt(index)) >= 0) {
      return findEanPrefix(index);
    }
    if (text.startsWith(PREFIX, index)) {
      return Optional.of(new IsbnPrefix(PREFIX, true, false));
    }
    for (final String prefix : INCORRECT_PREFIXES) {
      if (text.regionMatches(true, index, prefix, 0, prefix.length())) {
        return Optional.of(new IsbnPrefix(prefix, false, false));
      }
    }
    return Optional.empty();
  }

  private Optional<IsbnPrefix> findEanPrefix(final int index) {
    if (!checkEan || (index > 0 && Character.isLetter(text.charAt(index - 1)))) {
      return Optional.empty();
    }
    for (final String prefix : EAN_PREFIXES) {
      if (text.regionMatches(true, index, prefix, 0, prefix.length())) {
        return Optional.of(new IsbnPrefix(prefix, false, true));
      }
    }
    return Optional.empty();
  }

  private int scanPrefix(final int prefixBegin, final IsbnPrefix prefix) {
    if (isbns.stream().anyMatch(isbn -> isbn.begin() <= prefixBegin && prefixBegin < isbn.end())) {
      return prefixBegin + 1;
    }
    final Optional<Integer> nameEnd = areas.findSkippedNameEnd(prefixBegin);
    if (nameEnd.isPresent()) {
      return nameEnd.get();
    }
    final Optional<TemplateElement> template = Innermost.find(analysis.getTemplates(), prefixBegin);
    final Optional<IdentifierTemplateParameter> parameter =
        template.flatMap(templateElement -> findParameter(templateElement, prefixBegin));
    if (parameter.isPresent() && parameter.get().valueBegin(text) >= prefixBegin) {
      return prefixBegin + prefix.text().length();
    }
    final boolean valid =
        Innermost.find(analysis.getExternalLinks(), prefixBegin)
            .map(link -> isInLinkText(link, prefixBegin))
            .orElse(true);
    return scanNumber(
        new IsbnCandidate(
            prefixBegin, prefix, valid, template.orElse(null), parameter.orElse(null)));
  }

  private static Optional<IdentifierTemplateParameter> findParameter(
      final TemplateElement template, final int index) {
    return IdentifierTemplateParameter.of(template).stream()
        .filter(
            candidate ->
                candidate.parameter().begin() - 1 <= index && index < candidate.parameter().end())
        .findFirst();
  }

  private static boolean isInLinkText(final ExternalLinkElement link, final int index) {
    return link.textBegin().stream().anyMatch(textBegin -> index >= textBegin);
  }

  private int scanNumber(final IsbnCandidate candidate) {
    final IsbnBounds bounds = findBounds(candidate);
    final IsbnSeparator separator = new IsbnSeparatorScanner(analysis, bounds.index()).scan();
    final IsbnNumber number =
        IsbnNumber.scan(text, separator.end(), bounds.correct() && separator.correct());
    if (number.isEmpty()) {
      if (!candidate.prefix().ean()
          && text.startsWith(candidate.prefix().text(), number.end())
          && !text.startsWith(ANCHOR_LINK, bounds.begin())) {
        isbns.add(
            new IsbnElement(
                bounds.begin(), number.end(), "", "", candidate.valid(), false, false, null));
      }
      return number.end();
    }
    final String cleanNumber =
        IdentifierValues.cleanNumber(
            analysis, number.numberBegin(), number.numberEnd(), IsbnElement.POSSIBLE_CHARACTERS);
    if (candidate.prefix().ean() && !isIsbnInEan(cleanNumber)) {
      return number.numberEnd();
    }
    final int end = separator.extendEnd(text, bounds.begin(), number.numberEnd());
    final boolean correctIsbn = number.correct() && candidate.prefix().correct();
    if (correctIsbn || !isIgnoredIncorrect(candidate)) {
      isbns.add(
          new IsbnElement(
              bounds.begin(),
              end,
              text.substring(number.numberBegin(), number.numberEnd()),
              cleanNumber,
              candidate.valid(),
              correctIsbn,
              false,
              null));
    }
    return end;
  }

  private boolean isIsbnInEan(final String number) {
    return ranges.isInAssignedRange(number);
  }

  private IsbnBounds findBounds(final IsbnCandidate candidate) {
    final int prefixBegin = candidate.prefixBegin();
    final int prefixEnd = prefixBegin + candidate.prefix().text().length();
    final int linkBegin = prefixBegin - IsbnSeparator.INTERNAL_LINK_BEGIN.length();
    final boolean inInternalLink =
        linkBegin >= 0 && text.startsWith(IsbnSeparator.INTERNAL_LINK_BEGIN, linkBegin);
    final int begin = inInternalLink ? linkBegin : prefixBegin;
    final int index =
        inInternalLink && isInternalLinkEnd(prefixEnd)
            ? prefixEnd + IsbnSeparator.INTERNAL_LINK_END.length()
            : prefixEnd;
    final int numberPrefixBegin = begin - NUMBER_PREFIXES.getFirst().length();
    final boolean hasNumberPrefix =
        numberPrefixBegin >= 0
            && NUMBER_PREFIXES.stream()
                .anyMatch(prefix -> text.startsWith(prefix, numberPrefixBegin));
    return new IsbnBounds(
        hasNumberPrefix ? numberPrefixBegin : begin, index, !inInternalLink && !hasNumberPrefix);
  }

  private boolean isInternalLinkEnd(final int index) {
    return index + IsbnSeparator.INTERNAL_LINK_END.length() < text.length()
        && text.startsWith(IsbnSeparator.INTERNAL_LINK_END, index);
  }

  private boolean isIgnoredIncorrect(final IsbnCandidate candidate) {
    final TemplateElement template = candidate.template();
    final IdentifierTemplateParameter parameter = candidate.parameter();
    return template != null
        && parameter != null
        && ignoredIncorrectTemplates.stream()
            .anyMatch(ignored -> ignored.ignoresParameter(template, parameter.name()));
  }

  private record IsbnPrefix(String text, boolean correct, boolean ean) {}

  private record IsbnCandidate(
      int prefixBegin,
      IsbnPrefix prefix,
      boolean valid,
      @Nullable TemplateElement template,
      @Nullable IdentifierTemplateParameter parameter) {}

  private record IsbnBounds(int begin, int index, boolean correct) {}
}
