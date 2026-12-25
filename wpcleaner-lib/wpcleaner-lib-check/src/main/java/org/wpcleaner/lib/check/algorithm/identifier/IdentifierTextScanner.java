package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.Innermost;
import org.wpcleaner.lib.check.algorithm.NextCharacterFinder;

public final class IdentifierTextScanner<E extends IdentifierElement> {

  private final PageAnalysis analysis;
  private final String text;
  private final IdentifierTextSyntax syntax;
  private @Nullable IdentifierTextAreas cachedAreas;
  private final List<IgnoredIdentifierTemplate> ignoredIncorrectTemplates;
  private final Function<IdentifierTextMatch, E> elementFactory;
  private final List<E> identifiers;

  public IdentifierTextScanner(
      final PageAnalysis analysis,
      final IdentifierTextSyntax syntax,
      final List<IgnoredIdentifierTemplate> ignoredIncorrectTemplates,
      final List<E> templateIdentifiers,
      final Function<IdentifierTextMatch, E> elementFactory) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.syntax = syntax;
    this.ignoredIncorrectTemplates = List.copyOf(ignoredIncorrectTemplates);
    this.elementFactory = elementFactory;
    this.identifiers = new ArrayList<>(templateIdentifiers);
  }

  public List<E> scan() {
    final NextCharacterFinder skippedAreaCandidates =
        new NextCharacterFinder(text, IdentifierTextAreas.SKIPPED_AREA_FIRST_CHARACTERS);
    final NextCharacterFinder prefixCandidates =
        new NextCharacterFinder(text, syntax.prefixFirstCharacters());
    int index = 0;
    int prefixBegin = findNextPrefixBegin(prefixCandidates, index);
    while (prefixBegin < text.length() - 1) {
      final int skippedAreaBegin = skippedAreaCandidates.next(index);
      index =
          skippedAreaBegin < prefixBegin
              ? areas().findSkippedEnd(skippedAreaBegin).orElse(skippedAreaBegin + 1)
              : scanAt(prefixBegin);
      if (prefixBegin < index) {
        prefixBegin = findNextPrefixBegin(prefixCandidates, index);
      }
    }
    return List.copyOf(identifiers);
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

  private IdentifierTextAreas areas() {
    IdentifierTextAreas areas = cachedAreas;
    if (areas == null) {
      areas = new IdentifierTextAreas(analysis);
      cachedAreas = areas;
    }
    return areas;
  }

  private Optional<Prefix> findPrefix(final int index) {
    if (text.startsWith(syntax.prefix(), index)) {
      return Optional.of(new Prefix(syntax.prefix(), true));
    }
    final String incorrectPrefix = syntax.incorrectPrefix();
    if (text.regionMatches(true, index, incorrectPrefix, 0, incorrectPrefix.length())
        && syntax.acceptsIncorrectPrefixEnd(text, index + incorrectPrefix.length())) {
      return Optional.of(new Prefix(incorrectPrefix, false));
    }
    return Optional.empty();
  }

  private int scanPrefix(final int prefixBegin, final Prefix prefix) {
    if (identifiers.stream()
        .anyMatch(
            identifier -> identifier.begin() <= prefixBegin && prefixBegin < identifier.end())) {
      return prefixBegin + 1;
    }
    final Optional<Integer> nameEnd = areas().findSkippedNameEnd(prefixBegin);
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
        new Candidate(prefixBegin, prefix, valid, template.orElse(null), parameter.orElse(null)));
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
    return link.textBegin().stream().anyMatch(textBegin -> index >= textBegin);
  }

  private int scanNumber(final Candidate candidate) {
    final int prefixBegin = candidate.prefixBegin();
    final int prefixEnd = prefixBegin + candidate.prefix().text().length();
    final int linkBegin = prefixBegin - IdentifierTextSeparator.INTERNAL_LINK_BEGIN.length();
    final boolean inInternalLink =
        linkBegin >= 0 && text.startsWith(IdentifierTextSeparator.INTERNAL_LINK_BEGIN, linkBegin);
    final int begin = inInternalLink ? linkBegin : prefixBegin;
    final int separatorBegin =
        inInternalLink && isInternalLinkEnd(prefixEnd)
            ? prefixEnd + IdentifierTextSeparator.INTERNAL_LINK_END.length()
            : prefixEnd;
    final IdentifierTextSeparator separator =
        IdentifierTextSeparator.scan(analysis, separatorBegin, syntax.incorrectBeginCharacters());
    final IdentifierTextNumber number =
        syntax
            .numberScanner()
            .scan(
                text,
                separator.end(),
                candidate.prefix().correct() && separator.correct() && !inInternalLink);
    if (number.isEmpty()) {
      if (text.startsWith(candidate.prefix().text(), number.end())
          && !text.startsWith(syntax.anchorLink(), begin)) {
        identifiers.add(
            elementFactory.apply(
                new IdentifierTextMatch(
                    begin, number.end(), number.end(), number.end(), candidate.valid(), false)));
      }
      return number.end();
    }
    final int end = separator.extendEnd(text, begin, number.numberEnd());
    if (number.correct() || !isIgnoredIncorrect(candidate)) {
      identifiers.add(
          elementFactory.apply(
              new IdentifierTextMatch(
                  begin,
                  end,
                  number.numberBegin(),
                  number.numberEnd(),
                  candidate.valid(),
                  number.correct())));
    }
    return end;
  }

  private boolean isInternalLinkEnd(final int index) {
    return index + IdentifierTextSeparator.INTERNAL_LINK_END.length() < text.length()
        && text.startsWith(IdentifierTextSeparator.INTERNAL_LINK_END, index);
  }

  private boolean isIgnoredIncorrect(final Candidate candidate) {
    final TemplateElement template = candidate.template();
    final IdentifierTemplateParameter parameter = candidate.parameter();
    return template != null
        && parameter != null
        && ignoredIncorrectTemplates.stream()
            .anyMatch(ignored -> ignored.ignoresParameter(template, parameter.name()));
  }

  private record Prefix(String text, boolean correct) {}

  private record Candidate(
      int prefixBegin,
      Prefix prefix,
      boolean valid,
      @Nullable TemplateElement template,
      @Nullable IdentifierTemplateParameter parameter) {}
}
