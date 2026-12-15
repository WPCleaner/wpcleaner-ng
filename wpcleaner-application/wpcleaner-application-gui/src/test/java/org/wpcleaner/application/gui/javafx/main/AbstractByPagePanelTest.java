package org.wpcleaner.application.gui.javafx.main;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.api.CurrentUserService;
import org.wpcleaner.api.api.query.meta.siteinfo.Namespace;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;
import org.wpcleaner.application.base.ApplicationLogin;
import org.wpcleaner.application.gui.javafx.JavaFxTest;
import org.wpcleaner.application.gui.javafx.JavaFxWindowsRegistry;
import org.wpcleaner.application.gui.javafx.pagelist.JavaFxPageListWindow;

abstract class AbstractByPagePanelTest extends JavaFxTest {

  static final WikiDefinition WIKI = WikipediaDefinitions.FR;

  @Autowired private CurrentUserService currentUserService;
  @Autowired private ApplicationLogin guiLogin;
  @Autowired private JavaFxMainWindowFactory mainWindowFactory;
  @Autowired private JavaFxWindowsRegistry windowsRegistry;

  @AfterEach
  void tearDown() throws InterruptedException, ExecutionException, TimeoutException {
    runOnJavaFx(windowsRegistry::closeAllWindows);
    currentUserService.logout();
  }

  JavaFxMainWindow displayMainWindow()
      throws InterruptedException, ExecutionException, TimeoutException {
    guiLogin.login(
        WIKI, "Jane Doe", ApplicationLogin.LoginData.of(ApplicationLogin.USER_NAMESPACES));
    mainWindowFactory.displayMainWindow();
    return waitForWindow(windowsRegistry, JavaFxMainWindow.class);
  }

  JavaFxMainWindow displayMainWindowWithNamespace(
      final int namespaceId, final String canonical, final String name)
      throws InterruptedException, ExecutionException, TimeoutException {
    final List<Namespace> namespaces = new ArrayList<>(ApplicationLogin.USER_NAMESPACES);
    namespaces.add(new Namespace(canonical, "first-letter", false, namespaceId, name, name, true));
    guiLogin.login(WIKI, "Jane Doe", ApplicationLogin.LoginData.of(namespaces));
    mainWindowFactory.displayMainWindow();
    return waitForWindow(windowsRegistry, JavaFxMainWindow.class);
  }

  void fireButton(final JavaFxMainWindow mainWindow, final String buttonId, final String pageName)
      throws InterruptedException, ExecutionException, TimeoutException {
    final Button button = waitForJavaFx(() -> find(mainWindow, buttonId, Button.class));
    selectPage(mainWindow, pageName);
    Platform.runLater(button::fire);
  }

  void selectPage(final JavaFxMainWindow mainWindow, final String pageName)
      throws InterruptedException, ExecutionException, TimeoutException {
    runOnJavaFx(
        () -> {
          final ComboBox<String> page =
              lookupGeneric(mainWindow, PageInput.PAGE_ID, ComboBox.class);
          page.setValue(pageName);
        });
  }

  JavaFxPageListWindow waitForPageListWindow()
      throws InterruptedException, ExecutionException, TimeoutException {
    return waitForWindow(windowsRegistry, JavaFxPageListWindow.class);
  }

  List<String> getPages(final JavaFxPageListWindow listWindow)
      throws InterruptedException, ExecutionException, TimeoutException {
    final ListView<String> pages =
        waitForJavaFx(
            () ->
                Optional.<ListView<String>>of(
                        lookupGeneric(listWindow, JavaFxPageListWindow.PAGES_ID, ListView.class))
                    .filter(list -> !list.getItems().isEmpty()));
    return callOnJavaFx(() -> List.copyOf(pages.getItems()));
  }
}
