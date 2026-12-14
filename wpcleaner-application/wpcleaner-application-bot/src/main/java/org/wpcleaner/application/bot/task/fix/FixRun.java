package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.nio.file.Path;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.script.FixTask;

public record FixRun(
    FixTask task,
    SelectedFixes fixes,
    WikiDefinition wiki,
    WikiReader wikiReader,
    FixReport report,
    Path simulationFolder,
    String username) {}
