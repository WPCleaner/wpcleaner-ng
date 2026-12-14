package org.wpcleaner.api.api.query.prop.templates;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.wpcleaner.api.ApiSpringBootTest;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.repository.CaseType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

@ApiSpringBootTest
class MockApiTemplatesTest {

  private static final Namespace TEMPLATE_NAMESPACE =
      new Namespace(
          CommonNamespaces.TEMPLATE.id, "Template", "Template", List.of(), CaseType.FIRST_LETTER);
  private static final WikiDefinition WIKI = WikipediaDefinitions.FR;
  private static final List<String> TITLES = List.of("Paris");
  private static final Map<String, String> CONTINUATION =
      Map.of("gtlcontinue", "681159|10|Modèle:Lien", "continue", "gtlcontinue||");

  @Autowired private ApiTemplates apiTemplates;
  @Autowired private MockApiTemplates mockApiTemplates;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @BeforeEach
  void setUp() {
    mediaWikiServer.reset();
  }

  @DisplayName("Retrieve templates by title returns the templates given to the mock")
  @Test
  void retrieveTemplatesByTitle() {
    final TemplatesQuery options =
        TemplatesQuery.emptyBuilder()
            .direction(TemplatesParameters.Direction.DESCENDING)
            .limit(Limit.max())
            .namespace(Set.of(TEMPLATE_NAMESPACE))
            .templates(List.of("Modèle:Lien"))
            .build();
    final List<Template> templates =
        List.of(
            new Template(false, 10, 12_345, "Modèle:Lien"),
            new Template(true, 10, null, "Modèle:Inexistant"));
    mockApiTemplates.givenRetrieveTemplatesByTitle(WIKI, TITLES, options).willReturn(templates);

    final List<Template> result = apiTemplates.retrieveTemplatesByTitle(WIKI, TITLES, options);

    mediaWikiServer.verify();
    Assertions.assertThat(result).isEqualTo(templates);
  }

  @DisplayName("Retrieve templates by page ID returns the templates given to the mock")
  @Test
  void retrieveTemplatesByPageId() {
    final List<Template> templates = List.of(new Template(true, 10, null, "Modèle:Inexistant"));
    mockApiTemplates
        .givenRetrieveTemplatesByPageId(WIKI, List.of(681_159), null)
        .willReturn(templates);

    final List<Template> result =
        apiTemplates.retrieveTemplatesByPageId(WIKI, List.of(681_159), null);

    mediaWikiServer.verify();
    Assertions.assertThat(result).isEqualTo(templates);
  }

  @DisplayName("Retrieve templates follows the continuation")
  @Test
  void retrieveTemplatesWithContinuation() {
    mockApiTemplates
        .givenRetrieveTemplatesByTitle(WIKI, TITLES, null)
        .willReturn(List.of(new Template(false, 10, 1, "Modèle:A")), CONTINUATION);
    mockApiTemplates
        .givenRetrieveTemplatesByTitle(WIKI, TITLES, null, CONTINUATION)
        .willReturn(List.of(new Template(true, 10, null, "Modèle:B")));

    final List<Template> result = apiTemplates.retrieveTemplatesByTitle(WIKI, TITLES, null);

    mediaWikiServer.verify();
    Assertions.assertThat(result)
        .containsExactly(
            new Template(false, 10, 1, "Modèle:A"), new Template(true, 10, null, "Modèle:B"));
  }

  @DisplayName("Retrieve templates by title fails when the mock fails")
  @Test
  void retrieveTemplatesByTitleWhenFailing() {
    mockApiTemplates.givenRetrieveTemplatesByTitle(WIKI, TITLES, null).willFail();

    Assertions.assertThatThrownBy(() -> apiTemplates.retrieveTemplatesByTitle(WIKI, TITLES, null))
        .isInstanceOf(HttpServerErrorException.class);
  }
}
