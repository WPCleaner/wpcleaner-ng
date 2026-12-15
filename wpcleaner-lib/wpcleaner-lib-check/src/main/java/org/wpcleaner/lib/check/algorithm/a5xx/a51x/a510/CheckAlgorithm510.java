package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a510;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm510 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 510;
  private static final Set<String> UNEXPANDED_PIPE_TRICK_TAGS =
      Set.of(WikiTagType.GALLERY.getNormalizedName(), WikiTagType.REF.getNormalizedName());
  private static final char NAMESPACE_SEPARATOR = ':';
  private static final char ANCHOR_SEPARATOR = '#';
  private static final char SUBPAGE_SEPARATOR = '/';
  private static final char COMMA = ',';
  private static final char PARENTHESIS_BEGIN = '(';
  private static final char PARENTHESIS_END = ')';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<CompleteTagElement> unexpandedAreas =
        analysis.getCompleteTags().stream()
            .filter(tag -> UNEXPANDED_PIPE_TRICK_TAGS.contains(tag.startTag().normalizedName()))
            .toList();
    final boolean automaticAllowed =
        analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id;
    final boolean redirect = analysis.getRedirect().isPresent();
    return analysis.getInternalLinks().stream()
        .filter(link -> link.text() != null && link.text().isEmpty())
        .flatMap(
            link ->
                createError(
                    link,
                    link.isInsideOne(unexpandedAreas),
                    automaticAllowed,
                    redirect,
                    analysis.getLinkTrail())
                    .stream())
        .toList();
  }

  private static Optional<CheckError> createError(
      final InternalLinkElement link,
      final boolean inUnexpandedArea,
      final boolean automaticAllowed,
      final boolean redirect,
      final LinkTrail linkTrail) {
    final List<Replacement> replacements;
    if (inUnexpandedArea) {
      replacements = createExpansionReplacements(link, automaticAllowed, linkTrail);
    } else if (link.target().length() > 1 && link.target().charAt(0) == SUBPAGE_SEPARATOR) {
      replacements = createSubpageReplacements(link);
    } else if (link.anchor() != null && !link.anchor().isEmpty()) {
      replacements = createAnchorReplacements(link, automaticAllowed && redirect, linkTrail);
    } else {
      return Optional.empty();
    }
    return Optional.of(new CheckError(ALGORITHM_NUMBER, link.begin(), link.end(), replacements));
  }

  private static List<Replacement> createExpansionReplacements(
      final InternalLinkElement link, final boolean automaticAllowed, final LinkTrail linkTrail) {
    final String expanded =
        InternalLinkBuilder.from(link)
            .withLinkTrail(linkTrail)
            .withText(expandPipeTrick(link))
            .build();
    final String simple = InternalLinkBuilder.from(link).build();
    return expanded.equals(simple)
        ? List.of(new Replacement(simple, automaticAllowed))
        : List.of(new Replacement(expanded, automaticAllowed), new Replacement(simple, false));
  }

  private static List<Replacement> createSubpageReplacements(final InternalLinkElement link) {
    return List.of(
        new Replacement(
            InternalLinkBuilder.to(link.target() + SUBPAGE_SEPARATOR)
                .withAnchor(link.anchor())
                .withColon(link.leadingColon())
                .build(),
            false),
        new Replacement(InternalLinkBuilder.from(link).build(), false));
  }

  private static List<Replacement> createAnchorReplacements(
      final InternalLinkElement link, final boolean automatic, final LinkTrail linkTrail) {
    return List.of(
        new Replacement(InternalLinkBuilder.from(link).build(), automatic),
        new Replacement(
            InternalLinkBuilder.from(link).withLinkTrail(linkTrail).withText(link.anchor()).build(),
            false));
  }

  private static String expandPipeTrick(final InternalLinkElement link) {
    final String fullTarget =
        link.anchor() == null ? link.target() : link.target() + ANCHOR_SEPARATOR + link.anchor();
    final int begin = findNamespaceEnd(fullTarget);
    final int end = findSuffixBegin(fullTarget);
    return (begin < end ? fullTarget.substring(begin, end) : fullTarget).trim();
  }

  private static int findNamespaceEnd(final String fullTarget) {
    final int separator = fullTarget.indexOf(NAMESPACE_SEPARATOR);
    return separator > 0 ? separator + 1 : 0;
  }

  private static int findSuffixBegin(final String fullTarget) {
    final int length = fullTarget.length();
    if (fullTarget.charAt(length - 1) == PARENTHESIS_END) {
      final int parenthesis = fullTarget.lastIndexOf(PARENTHESIS_BEGIN);
      if (parenthesis > 0) {
        return parenthesis;
      }
    }
    final int comma = fullTarget.indexOf(COMMA);
    return comma > 0 ? comma : length;
  }
}
