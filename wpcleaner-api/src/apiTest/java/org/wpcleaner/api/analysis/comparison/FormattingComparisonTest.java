package org.wpcleaner.api.analysis.comparison;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.wpcleaner.api.SpringBootTestConfig;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisFactory;
import org.wpcleaner.api.api.parse.ApiParse;
import org.wpcleaner.api.api.parse.ParseParameters;
import org.wpcleaner.api.api.parse.ParseQuery;
import org.wpcleaner.api.hook.login.LoginHook;
import org.wpcleaner.api.hook.login.WPCleanerConfigurationLoader;
import org.wpcleaner.api.progress.ProgressTracker;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

@SpringBootTest(classes = SpringBootTestConfig.class)
class FormattingComparisonTest {

  private static final String PARSE_TITLE = "WPCleanerNG formatting comparison";
  private static final WikiDefinition WIKI = WikipediaDefinitions.EN;
  private static final List<String> SNIPPETS =
      List.of(
          "a ''b'' '''c''' d",
          "'''''a''''' b",
          "'''''a'' b'''",
          "'''a ''b''''' c",
          "''''a'''",
          "''''''a'''''",
          "''a\n'''b",
          "x a'''b''",
          "a '''b ab'''c'''d''",
          "a ''' b''",
          "a'''''",
          "a'''''0",
          "a'''''<!-- c -->",
          "'''''x",
          "'<!-- x -->'a''",
          "<nowiki>''a''</nowiki>",
          "''a<span title=\"''\">b</span>''",
          "{|\n| ''a || b''\n|}",
          "{|\n|+ ''a\n|-\n! b'' !! c\n|}",
          "l'''a''' b",
          "L'''''a''''' b",
          "''a'''b'''c''",
          "'''a''b'''c''",
          "''a'''",
          "'''a''",
          "a ''b'' c'''d",
          "''a\n\nb''",
          "* ''a\n* b''",
          "''a'''''b'''",
          "'''a'''''b''",
          "''''''''a''",
          "x ''a'' l'''b",
          "é'''a'' b",
          "''a\n b''");

  @Autowired private ApiParse apiParse;
  @Autowired private LoginHook loginHook;
  @Autowired private PageAnalysisFactory pageAnalysisFactory;

  @DisplayName("Compare formatting analysis with MediaWiki HTML on snippets")
  @Test
  void compareWithMediaWiki() {
    // GIVEN
    loginHook.executeHook(
        WIKI, WPCleanerConfigurationLoader.GENERAL_USERNAME, ProgressTracker.NOOP);
    final SoftAssertions softly = new SoftAssertions();

    // WHEN
    for (final String snippet : SNIPPETS) {
      final String html =
          Optional.ofNullable(
                  apiParse
                      .parse(
                          WIKI,
                          new ParseQuery(
                              PARSE_TITLE, snippet, Set.of(ParseParameters.Properties.TEXT)))
                      .text())
              .orElse("");
      final PageAnalysis analysis = pageAnalysisFactory.analysis(WIKI, PARSE_TITLE, snippet);

      // THEN
      softly
          .assertThat(FormattingStructure.fromAnalysis(analysis))
          .as("formatting of %s", snippet.replace("\n", "\\n"))
          .isEqualTo(FormattingStructure.fromHtml(html));
    }
    softly.assertAll();
  }
}
