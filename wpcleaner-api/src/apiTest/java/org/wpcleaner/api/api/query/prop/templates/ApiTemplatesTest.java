package org.wpcleaner.api.api.query.prop.templates;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.wpcleaner.api.SpringBootTestConfig;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.repository.CaseType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

@SpringBootTest(classes = SpringBootTestConfig.class)
class ApiTemplatesTest {

  private static final Namespace TEMPLATE_NAMESPACE =
      new Namespace(
          CommonNamespaces.TEMPLATE.id, "Template", "Template", List.of(), CaseType.FIRST_LETTER);

  private static final int MAIN_PAGE_ID = 15_580_374;

  @Autowired private ApiTemplates apiTemplates;

  @DisplayName("Retrieve all templates of a page, following the continuation")
  @Test
  void retrieveTemplatesWithContinuation() {
    final TemplatesQuery options = TemplatesQuery.emptyBuilder().limit(Limit.of(5)).build();

    final List<Template> templates =
        apiTemplates.retrieveTemplatesByTitle(
            WikipediaDefinitions.EN, List.of("Main Page"), options);

    Assertions.assertThat(templates)
        .as("templates")
        .hasSizeGreaterThan(5)
        .doesNotHaveDuplicates()
        .allMatch(template -> template.title() != null && !template.missing());
  }

  @DisplayName("Retrieve templates filtered by namespace in descending order")
  @Test
  void retrieveTemplatesWithNamespaceAndDirection() {
    final TemplatesQuery options =
        TemplatesQuery.emptyBuilder()
            .direction(TemplatesParameters.Direction.DESCENDING)
            .limit(Limit.max())
            .namespace(Set.of(TEMPLATE_NAMESPACE))
            .build();

    final List<Template> templates =
        apiTemplates.retrieveTemplatesByTitle(WikipediaDefinitions.EN, List.of("Paris"), options);

    Assertions.assertThat(templates)
        .as("templates")
        .isNotEmpty()
        .allMatch(template -> Integer.valueOf(TEMPLATE_NAMESPACE.id()).equals(template.ns()));
  }

  @DisplayName("Retrieve templates restricted to some templates")
  @Test
  void retrieveTemplatesWithTemplates() {
    final TemplatesQuery options =
        TemplatesQuery.emptyBuilder()
            .templates(List.of("Template:Reflist", "Template:NonExistentTemplate123456789"))
            .build();

    final List<Template> templates =
        apiTemplates.retrieveTemplatesByTitle(WikipediaDefinitions.EN, List.of("Paris"), options);

    Assertions.assertThat(templates)
        .extracting(Template::title)
        .containsExactly("Template:Reflist");
  }

  @DisplayName("Retrieve templates by page ID")
  @Test
  void retrieveTemplatesByPageId() {
    final TemplatesQuery options = TemplatesQuery.emptyBuilder().limit(Limit.of(5)).build();
    final List<Template> templatesByTitle =
        apiTemplates.retrieveTemplatesByTitle(
            WikipediaDefinitions.EN, List.of("Main Page"), options);
    final List<Template> templatesById =
        apiTemplates.retrieveTemplatesByPageId(
            WikipediaDefinitions.EN, List.of(MAIN_PAGE_ID), options);

    Assertions.assertThat(templatesById).as("templates").isEqualTo(templatesByTitle);
  }

  @DisplayName("Retrieve templates for a missing page")
  @Test
  void retrieveTemplatesMissingPage() {
    final List<Template> templates =
        apiTemplates.retrieveTemplatesByTitle(
            WikipediaDefinitions.EN, List.of("NonExistentPageTitle123456789WPCleanerTest"), null);

    Assertions.assertThat(templates).as("templates").isEmpty();
  }
}
