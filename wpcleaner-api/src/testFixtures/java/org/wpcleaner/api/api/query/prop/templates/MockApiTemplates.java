package org.wpcleaner.api.api.query.prop.templates;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.api.ApiAnswer;
import org.wpcleaner.api.api.ApiParameters;
import org.wpcleaner.api.api.ApiRequestExpectation;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.QueryParameters;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

public final class MockApiTemplates {

  private final MockRestServiceServer mediaWikiServer;

  public MockApiTemplates(final MockRestServiceServer mediaWikiServer) {
    this.mediaWikiServer = mediaWikiServer;
  }

  public TemplatesAnswer givenRetrieveTemplatesByTitle(
      final WikiDefinition wiki,
      final List<String> titles,
      @Nullable final TemplatesQuery options) {
    return givenRetrieveTemplatesByTitle(wiki, titles, options, Map.of());
  }

  public TemplatesAnswer givenRetrieveTemplatesByTitle(
      final WikiDefinition wiki,
      final List<String> titles,
      @Nullable final TemplatesQuery options,
      final Map<String, String> continuation) {
    return givenRetrieveTemplates(
        wiki, QueryParameters.TITLES.value, titles, options, continuation);
  }

  public TemplatesAnswer givenRetrieveTemplatesByPageId(
      final WikiDefinition wiki,
      final List<Integer> pageIds,
      @Nullable final TemplatesQuery options) {
    return givenRetrieveTemplates(wiki, QueryParameters.PAGE_IDS.value, pageIds, options, Map.of());
  }

  private <T> TemplatesAnswer givenRetrieveTemplates(
      final WikiDefinition wiki,
      final String key,
      final List<T> values,
      @Nullable final TemplatesQuery options,
      final Map<String, String> continuation) {
    final ApiRequestExpectation request =
        ApiRequestExpectation.of(mediaWikiServer, wiki, ApiParameters.Action.QUERY);
    request.queryParam(QueryParameters.GENERATOR.value, QueryParameters.Properties.TEMPLATES.value);
    request.queryParam(QueryParameters.PROPERTIES.value, QueryParameters.Properties.INFO.value);
    request.queryParamCollection(key, values);
    if (options != null) {
      expectOptions(request, options);
    }
    continuation.forEach(request::queryParam);
    return new TemplatesAnswer(request.answer());
  }

  private static void expectOptions(
      final ApiRequestExpectation request, final TemplatesQuery options) {
    request.queryParam(
        TemplatesParameters.DIRECTION.value, options.direction(), direction -> direction.value);
    request.queryParam(TemplatesParameters.LIMIT.value, options.limit(), Limit::value);
    request.queryParamCollection(
        TemplatesParameters.NAMESPACE.value,
        options.namespace(),
        namespace -> Integer.toString(namespace.id()));
    request.queryParamCollection(TemplatesParameters.TEMPLATES.value, options.templates());
  }

  public record TemplatesAnswer(ApiAnswer answer) {

    public void willReturn(final List<Template> templates) {
      answer.willReturnQuery("pages", createTemplates(templates));
    }

    public void willReturn(final List<Template> templates, final Map<String, String> continuation) {
      answer.willReturn(
          Map.of("continue", continuation, "query", Map.of("pages", createTemplates(templates))));
    }

    public void willFail() {
      answer.willFail();
    }

    private static List<Map<String, @Nullable Object>> createTemplates(
        final List<Template> templates) {
      return templates.stream().map(TemplatesAnswer::createTemplate).toList();
    }

    private static Map<String, @Nullable Object> createTemplate(final Template template) {
      final Map<String, @Nullable Object> result = new LinkedHashMap<>();
      result.put("pageid", template.pageId());
      result.put("ns", template.ns());
      result.put("title", template.title());
      result.put("missing", template.missing() ? Boolean.TRUE : null);
      return result;
    }
  }
}
