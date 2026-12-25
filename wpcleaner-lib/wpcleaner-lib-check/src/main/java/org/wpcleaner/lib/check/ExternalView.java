package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.utils.GT;

public record ExternalView(String label, String url) implements Suggestion {

  public static ExternalView externalViewer(final String url) {
    return new ExternalView(GT._T("External Viewer"), url);
  }
}
