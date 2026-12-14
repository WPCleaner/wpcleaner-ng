package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a508;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.api.query.prop.templates.MockApiTemplates;
import org.wpcleaner.api.api.query.prop.templates.Template;
import org.wpcleaner.api.repository.CaseType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm508Test {

  private static final int ALGORITHM = 508;
  private static final String PAGE = "Paris";

  @Autowired private CheckAlgorithm508 algorithm;
  @Autowired private MissingTemplatesRetriever missingTemplatesRetriever;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private MockApiTemplates mockApiTemplates;
  @Autowired private MockRestServiceServer mediaWikiServer;
  @Autowired private NamespaceRepository namespaceRepository;

  @BeforeEach
  void setUp() {
    mediaWikiServer.reset();
    givenPriority("3");
    namespaceRepository.addNamespace(
        PageAnalysisTestFactory.WIKI,
        new Namespace(
            CommonNamespaces.TEMPLATE.id, "Template", "Modèle", List.of(), CaseType.FIRST_LETTER));
  }

  @DisplayName("should report nothing when the templates of the page were not retrieved")
  @Test
  void reportNothingWithoutData() {
    // GIVEN
    final String text = "a {{Unretrieved}} b";

    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(PAGE, text));

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report each use of a missing template, with its parameters")
  @Test
  void reportMissingTemplates() {
    // GIVEN
    final String text = "a {{Gone}} b {{Existing}} c {{Gone|x={{Existing}}}} d {{Gone}}";

    // WHEN
    final List<CheckError> errors =
        analyze(text, missing("Modèle:Gone"), existing("Modèle:Existing"));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "{{Gone}}", 0),
            error(text, "{{Gone|x={{Existing}}}}", 0),
            error(text, "{{Gone}}", 1));
  }

  @DisplayName("should compare titles after normalization of case and underscores")
  @Test
  void reportNormalizedTitles() {
    // GIVEN
    final String text = "a {{gone_normalized}} b {{Modèle:Gone normalized}}";

    // WHEN
    final List<CheckError> errors = analyze(text, missing("Modèle:Gone normalized"));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "{{gone_normalized}}", 0), error(text, "{{Modèle:Gone normalized}}", 0));
  }

  @DisplayName("should report a transclusion from another namespace")
  @Test
  void reportOtherNamespace() {
    // GIVEN
    final String text = "a {{:Gone article}} b {{Gone article}}";

    // WHEN
    final List<CheckError> errors = analyze(text, missing("Gone article"));

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "{{:Gone article}}", 0));
  }

  @DisplayName("should keep reporting missing templates after an edit of the text")
  @Test
  void reportAfterEdit() {
    // GIVEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(PAGE, "a {{Gone}}");
    givenTemplates(missing("Modèle:Gone")).storeIn(analysis);
    final String text = "{{Gone}} b {{Gone}}";

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis.withText(text));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "{{Gone}}", 0), error(text, "{{Gone}}", 1));
  }

  @DisplayName("should not call the API when the algorithm is not active")
  @Test
  void doNotRetrieveWhenInactive() {
    // GIVEN
    givenPriority("0");

    // WHEN
    final MissingTemplates retrieved =
        missingTemplatesRetriever.retrieveMissingTemplatesOf(PageAnalysisTestFactory.WIKI, PAGE);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(retrieved.titles()).isEmpty();
  }

  private void givenPriority(final String priority) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of("error_508_prio_frwiki", priority), Map.of(), "frwiki"));
  }

  private List<CheckError> analyze(final String text, final Template... templates) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(PAGE, text);
    givenTemplates(templates).storeIn(analysis);
    return algorithm.analyze(analysis);
  }

  private MissingTemplates givenTemplates(final Template... templates) {
    mockApiTemplates
        .givenRetrieveTemplatesByTitle(PageAnalysisTestFactory.WIKI, List.of(PAGE), null)
        .willReturn(List.of(templates));
    final MissingTemplates missingTemplates =
        missingTemplatesRetriever.retrieveMissingTemplatesOf(PageAnalysisTestFactory.WIKI, PAGE);
    mediaWikiServer.verify();
    mediaWikiServer.reset();
    return missingTemplates;
  }

  private static Template missing(final String title) {
    return new Template(true, 10, null, title);
  }

  private static Template existing(final String title) {
    return new Template(false, 10, 12_345, title);
  }

  private static CheckError error(final String text, final String found, final int occurrence) {
    int begin = -1;
    for (int i = 0; i <= occurrence; i++) {
      begin = text.indexOf(found, begin + 1);
    }
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of());
  }
}
