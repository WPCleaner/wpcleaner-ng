package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a090;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.lib.check.algorithm.link.ArticleLink;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

record LinkTemplates(
    ArticleLinkTemplates articleLinkTemplates, List<TemplateDefinition> linkTemplates) {

  private static final String PARAMETER_HISTORY_TEMPLATES = "history_templates";
  private static final String PARAMETER_LINK_TEMPLATES = "link_templates";
  private static final String PARAMETER_OLDID_TEMPLATES = "oldid_templates";
  private static final String PARAMETER_PREFIX_INDEX_TEMPLATES = "prefix_index_templates";

  LinkTemplates {
    linkTemplates = List.copyOf(linkTemplates);
  }

  static LinkTemplates of(final CheckAlgorithmConfiguration configuration) {
    return new LinkTemplates(
        new ArticleLinkTemplates(
            configuration.getTemplateDefinitions(
                PARAMETER_HISTORY_TEMPLATES, ArticleLinkTemplates.HISTORY_FIELDS),
            configuration.getTemplateDefinitions(
                PARAMETER_OLDID_TEMPLATES, ArticleLinkTemplates.OLDID_FIELDS),
            configuration.getTemplateDefinitions(
                PARAMETER_PREFIX_INDEX_TEMPLATES, ArticleLinkTemplates.PREFIX_INDEX_FIELDS)),
        configuration.getTemplateDefinitions(
            PARAMETER_LINK_TEMPLATES, List.of(ArticleLink.URL_FIELD, ArticleLink.TEXT_FIELD)));
  }
}
