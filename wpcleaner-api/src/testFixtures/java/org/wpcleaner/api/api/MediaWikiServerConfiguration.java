package org.wpcleaner.api.api;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.wpcleaner.api.api.edit.MockApiEdit;
import org.wpcleaner.api.api.expandtemplates.MockApiExpandTemplates;
import org.wpcleaner.api.api.login.MockApiLogin;
import org.wpcleaner.api.api.move.MockApiMove;
import org.wpcleaner.api.api.parse.MockApiParse;
import org.wpcleaner.api.api.query.list.abuselog.MockApiAbuseLog;
import org.wpcleaner.api.api.query.list.categorymembers.MockApiCategoryMembers;
import org.wpcleaner.api.api.query.list.embeddedin.MockApiEmbeddedIn;
import org.wpcleaner.api.api.query.list.linterrors.MockApiLintErrors;
import org.wpcleaner.api.api.query.list.random.MockApiRandom;
import org.wpcleaner.api.api.query.list.search.MockApiSearch;
import org.wpcleaner.api.api.query.list.tags.MockApiTags;
import org.wpcleaner.api.api.query.list.users.MockApiUsers;
import org.wpcleaner.api.api.query.meta.allmessages.MockApiAllMessages;
import org.wpcleaner.api.api.query.meta.siteinfo.MockApiSiteInfo;
import org.wpcleaner.api.api.query.meta.tokens.MockApiTokens;
import org.wpcleaner.api.api.query.prop.langlinks.MockApiLanglinks;
import org.wpcleaner.api.api.query.prop.links.MockApiLinks;
import org.wpcleaner.api.api.query.prop.linkshere.MockApiLinksHere;
import org.wpcleaner.api.api.query.prop.revisions.MockApiRevisions;
import org.wpcleaner.api.api.query.prop.templates.MockApiTemplates;
import org.wpcleaner.api.rest.lint.MockRestLint;

@ConditionalOnProperty(MediaWikiServerConfiguration.ENABLED_PROPERTY)
// Declares one mock per MediaWiki endpoint: grows with each endpoint supported by the API
@SuppressWarnings("PMD.CouplingBetweenObjects")
@TestConfiguration
public class MediaWikiServerConfiguration {

  public static final String ENABLED_PROPERTY = "wpcleaner.test.mediawiki-server";

  @Bean
  public MockRestServiceServer mediaWikiServer(final RestClient.Builder apiRestClientBuilder) {
    return MockRestServiceServer.bindTo(apiRestClientBuilder).build();
  }

  @Bean
  public MockApiLogin mockApiLogin(final MockRestServiceServer mediaWikiServer) {
    return new MockApiLogin(mediaWikiServer);
  }

  @Bean
  public MockApiEdit mockApiEdit(final MockRestServiceServer mediaWikiServer) {
    return new MockApiEdit(mediaWikiServer);
  }

  @Bean
  public MockApiExpandTemplates mockApiExpandTemplates(
      final MockRestServiceServer mediaWikiServer) {
    return new MockApiExpandTemplates(mediaWikiServer);
  }

  @Bean
  public MockApiMove mockApiMove(final MockRestServiceServer mediaWikiServer) {
    return new MockApiMove(mediaWikiServer);
  }

  @Bean
  public MockRestLint mockRestLint(final MockRestServiceServer mediaWikiServer) {
    return new MockRestLint(mediaWikiServer);
  }

  @Bean
  public MockApiAllMessages mockApiAllMessages(final MockRestServiceServer mediaWikiServer) {
    return new MockApiAllMessages(mediaWikiServer);
  }

  @Bean
  public MockApiCategoryMembers mockApiCategoryMembers(
      final MockRestServiceServer mediaWikiServer) {
    return new MockApiCategoryMembers(mediaWikiServer);
  }

  @Bean
  public MockApiEmbeddedIn mockApiEmbeddedIn(final MockRestServiceServer mediaWikiServer) {
    return new MockApiEmbeddedIn(mediaWikiServer);
  }

  @Bean
  public MockApiAbuseLog mockApiAbuseLog(final MockRestServiceServer mediaWikiServer) {
    return new MockApiAbuseLog(mediaWikiServer);
  }

  @Bean
  public MockApiLintErrors mockApiLintErrors(final MockRestServiceServer mediaWikiServer) {
    return new MockApiLintErrors(mediaWikiServer);
  }

  @Bean
  public MockApiParse mockApiParse(final MockRestServiceServer mediaWikiServer) {
    return new MockApiParse(mediaWikiServer);
  }

  @Bean
  public MockApiUsers mockApiUsers(final MockRestServiceServer mediaWikiServer) {
    return new MockApiUsers(mediaWikiServer);
  }

  @Bean
  public MockApiLanglinks mockApiLanglinks(final MockRestServiceServer mediaWikiServer) {
    return new MockApiLanglinks(mediaWikiServer);
  }

  @Bean
  public MockApiLinks mockApiLinks(final MockRestServiceServer mediaWikiServer) {
    return new MockApiLinks(mediaWikiServer);
  }

  @Bean
  public MockApiLinksHere mockApiLinksHere(final MockRestServiceServer mediaWikiServer) {
    return new MockApiLinksHere(mediaWikiServer);
  }

  @Bean
  public MockApiRandom mockApiRandom(final MockRestServiceServer mediaWikiServer) {
    return new MockApiRandom(mediaWikiServer);
  }

  @Bean
  public MockApiRevisions mockApiRevisions(final MockRestServiceServer mediaWikiServer) {
    return new MockApiRevisions(mediaWikiServer);
  }

  @Bean
  public MockApiTemplates mockApiTemplates(final MockRestServiceServer mediaWikiServer) {
    return new MockApiTemplates(mediaWikiServer);
  }

  @Bean
  public MockApiSearch mockApiSearch(final MockRestServiceServer mediaWikiServer) {
    return new MockApiSearch(mediaWikiServer);
  }

  @Bean
  public MockApiSiteInfo mockApiSiteInfo(final MockRestServiceServer mediaWikiServer) {
    return new MockApiSiteInfo(mediaWikiServer);
  }

  @Bean
  public MockApiTags mockApiTags(final MockRestServiceServer mediaWikiServer) {
    return new MockApiTags(mediaWikiServer);
  }

  @Bean
  public MockApiTokens mockApiTokens(final MockRestServiceServer mediaWikiServer) {
    return new MockApiTokens(mediaWikiServer);
  }
}
