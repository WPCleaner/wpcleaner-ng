package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a082;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;

@CheckSpringBootTest
class CheckAlgorithm082Test {

  private static final int ALGORITHM = 82;
  private static final String WIKTIONARY_URL = "https://fr.wiktionary.org/wiki/";
  private static final String CHAT_LINK = "[[wikt:chat]]";

  @Autowired private CheckAlgorithm082 algorithm;

  @DisplayName("should detect links to other projects and suggest their text")
  @Test
  void detectLinksToOtherProjects() {
    // GIVEN
    final String withText = "[[:wikt:chat noir|Chat]]";
    final String withAnchor = "[[w:Londres#Histoire|Londres]]";
    final String withEmptyText = "[[wikidata:Q90|]]";
    final String nested = "[[w:fr:Paris]]";
    final String sameUrlAsLanguage = "[[aen:London]]";
    final String text =
        String.join(
            " ",
            CHAT_LINK,
            withText,
            withAnchor,
            withEmptyText,
            nested,
            sameUrlAsLanguage,
            "[[en:Lyon]]",
            "[[:en:Lyon]]",
            "[[:den:Oslo]]",
            "[[Lyon]]",
            "[[Catégorie:Lyon]]");

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, CHAT_LINK, "chat", WIKTIONARY_URL + "chat"),
            error(text, withText, "Chat", WIKTIONARY_URL + "chat_noir"),
            error(text, withAnchor, "Londres", "https://en.wikipedia.org/wiki/Londres"),
            error(text, withEmptyText, "Q90", "https://www.wikidata.org/wiki/Q90"),
            error(text, nested, "fr:Paris", "https://en.wikipedia.org/wiki/fr:Paris"),
            error(text, sameUrlAsLanguage, "London", "https://en.wikipedia.org/wiki/London"));
  }

  @DisplayName("should not suggest an empty replacement")
  @Test
  void noEmptyReplacement() {
    // GIVEN
    final String text = "[[wikt:]]";

    // WHEN
    final List<CheckError> errors = analyze("Lyon", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                text.length(),
                List.of(new ExternalView("External Viewer", WIKTIONARY_URL))));
  }

  @DisplayName("should analyze only articles")
  @Test
  void analyzeOnlyArticles() {
    // WHEN
    final List<CheckError> userErrors = analyze("Utilisateur:Lyon", CHAT_LINK);
    final List<CheckError> templateErrors = analyze("Modèle:Lyon", CHAT_LINK);

    // THEN
    Assertions.assertThat(userErrors).isEmpty();
    Assertions.assertThat(templateErrors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError error(
      final String text, final String link, final String replacement, final String url) {
    final int begin = text.indexOf(link);
    final List<Suggestion> suggestions =
        Stream.<Suggestion>of(
                new Replacement(replacement, false), new ExternalView("External Viewer", url))
            .toList();
    return new CheckError(ALGORITHM, begin, begin + link.length(), suggestions);
  }
}
