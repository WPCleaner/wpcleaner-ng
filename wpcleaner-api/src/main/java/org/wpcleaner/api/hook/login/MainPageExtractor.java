package org.wpcleaner.api.hook.login;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.query.meta.siteinfo.General;
import org.wpcleaner.api.api.query.meta.siteinfo.SiteInfo;
import org.wpcleaner.api.repository.mainpage.MainPageRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class MainPageExtractor {

  private final MainPageRepository repository;

  public MainPageExtractor(final MainPageRepository repository) {
    this.repository = repository;
  }

  public void extract(final WikiDefinition wiki, final SiteInfo siteInfo) {
    Optional.ofNullable(siteInfo.general())
        .map(General::mainPage)
        .filter(mainPage -> !mainPage.isBlank())
        .ifPresent(mainPage -> repository.setMainPage(wiki, mainPage));
  }
}
