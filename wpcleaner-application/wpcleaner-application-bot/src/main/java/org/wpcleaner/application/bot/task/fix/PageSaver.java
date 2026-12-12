package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.lang.invoke.MethodHandles;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.wpcleaner.api.api.ApiException;
import org.wpcleaner.api.api.edit.ApiEditWrapper;
import org.wpcleaner.api.api.edit.Edit;
import org.wpcleaner.api.api.edit.EditQueryByTitle;
import org.wpcleaner.api.api.edit.EditQueryCommon;
import org.wpcleaner.lib.check.server.CheckWikiServer;

@Service
public class PageSaver {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
  private static final Set<String> BLOCKED_ERRORS = Set.of("blocked", "autoblocked");

  private final ApiEditWrapper apiEditWrapper;
  private final CheckWikiServer checkWikiServer;

  public PageSaver(final ApiEditWrapper apiEditWrapper, final CheckWikiServer checkWikiServer) {
    this.apiEditWrapper = apiEditWrapper;
    this.checkWikiServer = checkWikiServer;
  }

  public Optional<Edit> save(
      final FixedPage fixed, final Instant baseTimestamp, final String summary) {
    final Optional<Edit> edit = edit(fixed, baseTimestamp, summary);
    edit.ifPresent(_ -> markAsFixed(fixed));
    return edit;
  }

  private Optional<Edit> edit(
      final FixedPage fixed, final Instant baseTimestamp, final String summary) {
    final String title = fixed.analysis().getTitle();
    try {
      final Edit edit =
          apiEditWrapper.edit(
              fixed.analysis().getWiki(),
              new EditQueryByTitle(
                  title,
                  EditQueryCommon.emptyBuilder()
                      .text(fixed.analysis().getText())
                      .summary(summary)
                      .baseTimestamp(baseTimestamp)
                      .noCreate(true)
                      .bot(true)
                      .build()));
      if (Edit.RESULT_SUCCESS.equals(edit.result())) {
        return Optional.of(edit);
      }
      LOGGER.warn("Unable to save {}: {}", title, edit.result());
    } catch (final ApiException e) {
      if (e.getErrorCodes().stream().anyMatch(BLOCKED_ERRORS::contains)) {
        throw new IllegalStateException(
            "Account blocked while saving %s: %s".formatted(title, e.getMessage()), e);
      }
      LOGGER.warn("Unable to save {}: {}", title, e.getMessage());
    } catch (final RestClientException e) {
      LOGGER.warn("Unable to save {}: {}", title, e.getMessage());
    }
    return Optional.empty();
  }

  private void markAsFixed(final FixedPage fixed) {
    try {
      checkWikiServer.markAsFixed(fixed.analysis(), fixed.fullyFixedAlgorithms());
    } catch (final RestClientException e) {
      LOGGER.warn(
          "Unable to mark {} as fixed on Check Wiki: {}",
          fixed.analysis().getTitle(),
          e.getMessage());
    }
  }
}
