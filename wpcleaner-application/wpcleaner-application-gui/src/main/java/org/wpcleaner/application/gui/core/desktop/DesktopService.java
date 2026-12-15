package org.wpcleaner.application.gui.core.desktop;

/*
 * SPDX-FileCopyrightText: © 2024 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.awt.Desktop;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class DesktopService {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  @SuppressWarnings("SpellCheckingInspection")
  private static final List<String> BROWSERS =
      List.of(
          "x-www-browser",
          "google-chrome",
          "firefox",
          "opera",
          "epiphany",
          "konqueror",
          "conkeror",
          "midori",
          "kazehakase",
          "mozilla");

  public void browse(final String url) {
    try {
      browse(new URI(url), _ -> {});
    } catch (URISyntaxException e) {
      LOGGER.error("Error viewing page {}: {}", url, e.getMessage());
    }
  }

  public void browse(final URI uri, final Consumer<URI> defaultAction) {
    if (browseWithDesktop(uri)) {
      return;
    }

    final String osName = System.getProperty("os.name");
    if (browseByOS(uri, osName)) {
      return;
    }

    for (final String browser : BROWSERS) {
      if (browseWithBrowser(uri, browser, osName)) {
        return;
      }
    }

    defaultAction.accept(uri);
  }

  private boolean browseWithDesktop(final URI uri) {
    if (isBrowseSupportedByDesktop()) {
      try {
        Desktop.getDesktop().browse(uri);
        return true;
      } catch (IOException e) {
        LOGGER.error(
            "Exception using Desktop.browse(): {} - {}", e.getClass().getName(), e.getMessage());
      }
    }
    return false;
  }

  private boolean isBrowseSupportedByDesktop() {
    return Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE);
  }

  private boolean browseByOS(final URI uri, final String osName) {
    // Fallback on OS dependent method, see https://centerkey.com/java/browser/
    if (osName.startsWith("Mac OS")) {
      try {
        Class.forName("com.apple.eio.FileManager")
            .getDeclaredMethod("openURL", String.class)
            .invoke(null, uri.toString());
      } catch (ReflectiveOperationException e) {
        logErrorForOS(osName, e);
      }
      return true;
    }

    if (osName.startsWith("Windows")) {
      try {
        Runtime.getRuntime()
            .exec(new String[] {"rundll32", "url.dll,FileProtocolHandler ", uri.toString()});
      } catch (IOException e) {
        logErrorForOS(osName, e);
      }
      return true;
    }
    return false;
  }

  private void logErrorForOS(final String osName, final Exception e) {
    LOGGER.error(
        "Exception on {} for browseUrl(): {} - {}", osName, e.getClass().getName(), e.getMessage());
  }

  private boolean browseWithBrowser(final URI uri, final String browser, final String osName) {
    try {
      if (Runtime.getRuntime().exec(new String[] {"which", browser}).getInputStream().read()
          != -1) {
        Runtime.getRuntime().exec(new String[] {browser, uri.toString()});
        return true;
      }
    } catch (IOException e) {
      LOGGER.error(
          "Exception on {} for browseUrl() with browser {}: {} - {}",
          osName,
          browser,
          e.getClass().getName(),
          e.getMessage());
    }
    LOGGER.error("Unable to find an alternative browser for browseURL() among {}", BROWSERS);
    return false;
  }
}
