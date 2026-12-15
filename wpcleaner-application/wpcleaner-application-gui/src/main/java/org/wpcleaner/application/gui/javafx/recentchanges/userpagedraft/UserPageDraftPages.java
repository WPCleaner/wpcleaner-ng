package org.wpcleaner.application.gui.javafx.recentchanges.userpagedraft;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

record UserPageDraftPages(
    String userPageTitle,
    String userPageContent,
    String userTalkPageTitle,
    String userTalkPageContent,
    String initialSubPageName,
    String initialDraftContent) {}
