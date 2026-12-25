package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.query.list.abuselog.ApiAbuseLog;
import org.wpcleaner.api.api.query.list.categorymembers.ApiCategoryMembers;
import org.wpcleaner.api.api.query.list.linterrors.ApiLintErrors;
import org.wpcleaner.api.api.query.prop.revisions.ApiRevisions;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.request.RequestLimits;
import org.wpcleaner.lib.check.server.CheckWikiServer;

@Service
public class ReaderFactory {

  private final ApiAbuseLog apiAbuseLog;
  private final ApiCategoryMembers apiCategoryMembers;
  private final ApiLintErrors apiLintErrors;
  private final ApiRevisions apiRevisions;
  private final CheckWikiServer checkWikiServer;
  private final NamespaceRepository namespaceRepository;
  private final LinkedPagesExtractor linksExtractor;

  public ReaderFactory(
      final ApiAbuseLog apiAbuseLog,
      final ApiCategoryMembers apiCategoryMembers,
      final ApiLintErrors apiLintErrors,
      final ApiRevisions apiRevisions,
      final CheckWikiServer checkWikiServer,
      final NamespaceRepository namespaceRepository,
      final LinkedPagesExtractor linksExtractor) {
    this.apiAbuseLog = apiAbuseLog;
    this.apiCategoryMembers = apiCategoryMembers;
    this.apiLintErrors = apiLintErrors;
    this.apiRevisions = apiRevisions;
    this.checkWikiServer = checkWikiServer;
    this.namespaceRepository = namespaceRepository;
    this.linksExtractor = linksExtractor;
  }

  public WikiReader wikiReader(final WikiDefinition wiki, final RequestLimits limits) {
    return new WikiReader(
        wiki, apiAbuseLog, apiRevisions, apiCategoryMembers, apiLintErrors, limits);
  }

  public PageSourceReader pageSourceReader(final WikiDefinition wiki, final WikiReader wikiReader) {
    return new PageSourceReader(
        wiki, namespaceRepository.getNamespaces(wiki), linksExtractor, checkWikiServer, wikiReader);
  }
}
