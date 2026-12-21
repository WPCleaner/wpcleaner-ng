package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a526;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;

record YearLinkSuggestions(
    YearLink yearLink,
    String textAfterLink,
    boolean botCanAskForHelp,
    List<HelpRequest> helpRequests) {

  private static final String TEMPLATE_START_TEXT = "{{";
  private static final String CHARACTERS_BLOCKING_AUTOMATIC_HELP_REQUEST = "#()";

  List<Suggestion> build() {
    final List<Suggestion> suggestions = new ArrayList<>();
    completedLink().ifPresent(suggestions::add);
    suggestions.add(
        new Replacement(
            InternalLinkBuilder.from(yearLink.link()).withText(yearLink.fullTarget()).build()
                + afterLink(),
            false));
    suggestions.add(
        new Replacement(
            InternalLinkBuilder.to(yearLink.displayedYear())
                    .withText(yearLink.displayedYear())
                    .build()
                + afterLink(),
            false));
    for (int index = 0; index < helpRequests.size(); index++) {
      suggestions.add(
          helpRequest(helpRequests.get(index), index == 0 && isAutomaticHelpRequestAllowed()));
    }
    return suggestions;
  }

  private String afterLink() {
    return textAfterLink + yearLink.textAfterYear();
  }

  private Optional<Replacement> completedLink() {
    if (!isLinkedYear(yearLink.displayedYear() + textAfterLink)) {
      return Optional.empty();
    }
    return Optional.of(
        new Replacement(
            InternalLinkBuilder.from(yearLink.link())
                .withText(yearLink.displayedYear() + textAfterLink)
                .build(),
            true));
  }

  private boolean isLinkedYear(final String year) {
    try {
      return Long.parseLong(year) == yearLink.linkedYear();
    } catch (final NumberFormatException _) {
      return false;
    }
  }

  private Replacement helpRequest(final HelpRequest request, final boolean automatic) {
    return new Replacement(
        InternalLinkBuilder.from(yearLink.link()).withText(yearLink.displayedYear()).build()
            + textAfterLink
            + request.text()
            + yearLink.textAfterYear(),
        request.label(),
        automatic);
  }

  private boolean isAutomaticHelpRequestAllowed() {
    return botCanAskForHelp
        && helpRequests.getFirst().text().startsWith(TEMPLATE_START_TEXT)
        && textAfterLink.isEmpty()
        && yearLink
            .fullTarget()
            .chars()
            .noneMatch(
                character -> CHARACTERS_BLOCKING_AUTOMATIC_HELP_REQUEST.indexOf(character) >= 0);
  }
}
