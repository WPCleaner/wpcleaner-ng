package org.wpcleaner.application.gui.javafx.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.PageAnalysisFactory;
import org.wpcleaner.api.api.CurrentUserService;
import org.wpcleaner.api.api.edit.ApiEditWrapper;
import org.wpcleaner.api.api.expandtemplates.ApiExpandTemplates;
import org.wpcleaner.api.api.query.prop.langlinks.ApiLanglinks;
import org.wpcleaner.api.api.query.prop.revisions.ApiRevisions;
import org.wpcleaner.api.repository.linktrail.LinkTrailRepository;
import org.wpcleaner.api.repository.linter.LinterCategoryRepository;
import org.wpcleaner.api.rest.lint.RestLint;
import org.wpcleaner.api.wiki.definition.KnownDefinitions;
import org.wpcleaner.application.gui.javafx.JavaFxWindowsRegistry;
import org.wpcleaner.application.gui.javafx.core.action.JavaFxActionServices;
import org.wpcleaner.application.gui.javafx.core.pageanalysis.coloration.PageSyntaxColorizer;
import org.wpcleaner.application.gui.javafx.core.style.JavaFxStylePropertiesRegistry;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindowServices;
import org.wpcleaner.lib.check.CheckAlgorithmRegistry;
import org.wpcleaner.lib.check.CheckWikiSummary;
import org.wpcleaner.lib.check.algorithm.a5xx.a50x.a508.MissingTemplatesRetriever;
import org.wpcleaner.lib.check.algorithm.a5xx.a51x.a515.RedirectsToPageRetriever;
import org.wpcleaner.lib.check.formatting.AutomaticFormatter;
import org.wpcleaner.lib.check.server.CheckWikiServer;
import org.wpcleaner.lib.image.ImageLoader;

@Service
public record JavaFxAnalysisWindowServices(
    JavaFxActionServices actionServices,
    ApiEditWrapper apiEdit,
    ApiExpandTemplates apiExpandTemplates,
    ApiLanglinks apiLanglinks,
    ApiRevisions apiRevisions,
    AutomaticFormatter automaticFormatter,
    CheckAlgorithmRegistry checkAlgorithmRegistry,
    CheckWikiServer checkWikiServer,
    CheckWikiSummary checkWikiSummary,
    PageSyntaxColorizer colorizer,
    ImageLoader imageLoader,
    KnownDefinitions knownDefinitions,
    LinkTrailRepository linkTrails,
    LinterCategoryRepository linterCategories,
    MissingTemplatesRetriever missingTemplatesRetriever,
    PageAnalysisFactory pageAnalysisFactory,
    RedirectsToPageRetriever redirectsToPageRetriever,
    RestLint restLint,
    JavaFxStylePropertiesRegistry styleRegistry,
    CurrentUserService user,
    JavaFxWindowsRegistry windowsRegistry)
    implements JavaFxWindowServices {}
