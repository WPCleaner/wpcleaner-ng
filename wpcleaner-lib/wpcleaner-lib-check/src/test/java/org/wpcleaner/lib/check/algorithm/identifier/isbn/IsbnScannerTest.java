package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckSpringBootTest;

@CheckSpringBootTest
class IsbnScannerTest {

  private static final String TITLE = "Test";

  @Autowired private IsbnScanner scanner;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, WPCleanerConfiguration.EMPTY);
  }

  @DisplayName("should find ISBN in plain text and check their syntax")
  @Test
  void scanPlainText() {
    // GIVEN
    final String text =
        """
        Correct ISBN 978-2-07-036024-6 here.
        Lowercase isbn 2070360245.
        Inverted ISNB 2070360245.
        No space ISBN2070360245.
        Colon ISBN: 2070360245.
        Non-breaking ISBN&nbsp;2070360245.
        Linked [[ISBN]] 2070360245.
        Prefixed 10-ISBN 2070360245.
        Letter ISBN 2070360245a.
        Incorrect character ISBN 2070:360245.
        Space before number ISBN - 2070360245.
        Internal link ISBN [[2070360245]].
        External link ISBN [http://example.com 2070360245].
        Tag ISBN <span>2070360245</span>.
        Empty ISBN ISBN 080442957X.
        """;

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(
            isbn -> text.substring(isbn.begin(), isbn.end()),
            IsbnElement::number,
            IsbnElement::valid,
            IsbnElement::correct)
        .containsExactly(
            Tuple.tuple("ISBN 978-2-07-036024-6", "9782070360246", true, true),
            Tuple.tuple("isbn 2070360245", "2070360245", true, false),
            Tuple.tuple("ISNB 2070360245", "2070360245", true, false),
            Tuple.tuple("ISBN2070360245", "2070360245", true, false),
            Tuple.tuple("ISBN: 2070360245", "2070360245", true, false),
            Tuple.tuple("ISBN&nbsp;2070360245", "2070360245", true, false),
            Tuple.tuple("[[ISBN]] 2070360245", "2070360245", true, false),
            Tuple.tuple("10-ISBN 2070360245", "2070360245", true, false),
            Tuple.tuple("ISBN 2070360245", "2070360245", true, false),
            Tuple.tuple("ISBN 2070:360245", "2070360245", true, false),
            Tuple.tuple("ISBN - 2070360245", "2070360245", true, false),
            Tuple.tuple("ISBN [[2070360245]]", "2070360245", true, false),
            Tuple.tuple("ISBN [http://example.com 2070360245]", "2070360245", true, false),
            Tuple.tuple("ISBN <span>2070360245", "2070360245", true, false),
            Tuple.tuple("ISBN ", "", true, false),
            Tuple.tuple("ISBN 080442957X", "080442957X", true, true));
  }

  @DisplayName("should mark ISBN outside the text of external links as invalid")
  @Test
  void scanExternalLinks() {
    // GIVEN
    final String text =
        "[http://example.com/ISBN2070360245] [http://example.com/a ISBN 2070360245]";

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(isbn -> text.substring(isbn.begin(), isbn.end()), IsbnElement::valid)
        .containsExactly(
            Tuple.tuple("ISBN2070360245", false), Tuple.tuple("ISBN 2070360245", true));
  }

  @DisplayName("should ignore ISBN in comments, non wiki tags, template names and image names")
  @Test
  void ignoreSpecialPlaces() {
    // GIVEN
    final String text =
        """
        <!-- ISBN 2070360245 -->
        <nowiki>ISBN 2070360245</nowiki>
        {{ISBN 2070360245}}
        {{ISBN 2070360245|x}}
        {{Book|ISBN 2070360245}}
        [[File:ISBN 2070360245.jpg|thumb]]
        [[File:ISBN 2070360245.jpg]]
        [[ex:ISBN 2070360245]]
        [[ISBN#Format]]
        """;

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns).isEmpty();
  }

  @DisplayName("should find ISBN in the text of template parameters and images")
  @Test
  void scanTextInParameters() {
    // GIVEN
    final String text =
        "{{Book|title=Book ISBN 2070360245}} [[File:Lyon.jpg|thumb|Caption ISBN 2070360245]]";

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(
            isbn -> text.substring(isbn.begin(), isbn.end()),
            IsbnElement::correct,
            IsbnElement::isTemplateParameter)
        .containsExactly(
            Tuple.tuple("ISBN 2070360245", true, false),
            Tuple.tuple("ISBN 2070360245", true, false));
  }

  @DisplayName("should find ISBN in the default ISBN template")
  @Test
  void scanDefaultIsbnTemplate() {
    // GIVEN
    final String text =
        """
        {{ISBN|2-07-036024-5}}
        {{ISBN| 2070:360245 }}
        {{ISBN|0-8044-2957-x}}
        {{ISBN|2070360245<!-- comment -->}}
        10-{{ISBN|2070360245}}
        110-{{ISBN|2070360245}}
        {{ISBN|}}
        """;

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(
            isbn -> text.substring(isbn.begin(), isbn.end()),
            IsbnElement::value,
            IsbnElement::number,
            IsbnElement::correct,
            IsbnElement::isTemplateParameter)
        .containsExactly(
            Tuple.tuple("2-07-036024-5", "2-07-036024-5", "2070360245", true, true),
            Tuple.tuple("2070:360245", "2070:360245", "2070360245", false, true),
            Tuple.tuple("0-8044-2957-x", "0-8044-2957-x", "080442957X", false, true),
            Tuple.tuple(
                "2070360245<!-- comment -->",
                "2070360245<!-- comment -->",
                "2070360245",
                true,
                true),
            Tuple.tuple("10-{{ISBN|2070360245}}", "2070360245", "2070360245", false, true),
            Tuple.tuple("2070360245", "2070360245", "2070360245", true, true));
  }

  @DisplayName("should find ISBN in the configured ISBN templates")
  @Test
  void scanConfiguredIsbnTemplates() {
    // GIVEN
    givenConfiguration(Map.of("general_isbn_templates", "Book number|number,other\nIsbn|"));
    final String text =
        "{{Book number|number=2070360245|other=080442957X|1=2070360245}} {{ISBN|2070360245}}"
            + " {{Isbn|=2070360245}}";

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(IsbnElement::value)
        .containsExactly("2070360245", "080442957X");
  }

  @DisplayName("should find ISBN in templates requesting help, only when the value looks like one")
  @Test
  void scanHelpNeededTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of("general_isbn_help_needed_templates", "ISBN help\nISBN check|number"));
    final String text =
        "{{ISBN help|2070360245}} {{ISBN help|unknown}} {{ISBN check|number=080442957X}}";

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(IsbnElement::value, IsbnElement::helpRequested)
        .containsExactly(Tuple.tuple("2070360245", true), Tuple.tuple("080442957X", true));
  }

  @DisplayName("should find ISBN in ISBN parameters of any template")
  @Test
  void scanIsbnParameters() {
    // GIVEN
    final String text =
        """
        {{Cite book|ISBN=2070360245|isbn2=080442957X|isbnx=2070360245|Isbn=unknown}}
        {{Cite book|isbn={{#property:P212}}|isbn2= {{#property:p957}} |isbn3=}}
        """;

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(IsbnElement::value, IsbnElement::correct, IsbnElement::isTemplateParameter)
        .containsExactly(
            Tuple.tuple("2070360245", true, true),
            Tuple.tuple("080442957X", true, true),
            Tuple.tuple("unknown", false, true));
  }

  @DisplayName("should ignore templates and parameters configured as ignored")
  @Test
  void ignoreTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of(
            "isbn_ignore_templates",
            """
                Cite book|lang|fr
                Cite web|||isbn2
                Cite journal|ignore
                """));
    final String text =
        """
        {{Cite book|lang=fr|isbn=1}}
        {{Cite book|lang=en|isbn=2}}
        {{Cite web|isbn=3|isbn2=4}}
        {{Cite journal|ignore=|isbn=5}}
        {{Cite journal|isbn=6}}
        """;

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns).extracting(IsbnElement::value).containsExactly("2", "3", "6");
  }

  @DisplayName("should ignore incorrect ISBN in the text of parameters configured as ignored")
  @Test
  void ignoreIncorrectTemplates() {
    // GIVEN
    givenConfiguration(Map.of("isbn_ignore_incorrect_templates", "Book|title\nBook"));
    final String text =
        """
        {{Book|title=A isbn 2070360245}}
        {{Book|title=B ISBN 2070360245}}
        {{Book|other=C isbn 2070360245}}
        """;

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(isbn -> text.substring(isbn.begin(), isbn.end()), IsbnElement::correct)
        .containsExactly(
            Tuple.tuple("ISBN 2070360245", true), Tuple.tuple("isbn 2070360245", false));
  }

  @DisplayName("should check the checksum of ISBN-10 and ISBN-13")
  @Test
  void checkChecksum() {
    // GIVEN
    final String text =
        "ISBN 2070360245, ISBN 2070360246, ISBN 080442957X, ISBN 978-2-07-036024-6,"
            + " ISBN 9782070360245, ISBN 207036024, ISBN 20703A0245";

    // WHEN
    final List<IsbnElement> isbns = scan(text);

    // THEN
    Assertions.assertThat(isbns)
        .extracting(IsbnElement::number, IsbnElement::hasValidChecksum)
        .containsExactly(
            Tuple.tuple("2070360245", true),
            Tuple.tuple("2070360246", false),
            Tuple.tuple("080442957X", true),
            Tuple.tuple("9782070360246", true),
            Tuple.tuple("9782070360245", false),
            Tuple.tuple("207036024", false),
            Tuple.tuple("20703", false));
  }

  private List<IsbnElement> scan(final String text) {
    return scanner.scan(PageAnalysisTestFactory.createPageAnalysis(TITLE, text));
  }

  private void givenConfiguration(final Map<String, String> properties) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(properties, Map.of()));
  }
}
