package org.wpcleaner.application.gui.javafx.main;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javafx.application.Platform;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.prop.links.Link;
import org.wpcleaner.api.api.query.prop.links.LinksQuery;
import org.wpcleaner.api.api.query.prop.links.MockApiLinks;
import org.wpcleaner.api.api.query.prop.links.Page;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.pagelist.JavaFxPageListWindow;

@GuiSpringBootTest
class ByPagePanelInternalLinksTest extends AbstractByPagePanelTest {

  @Autowired private MockApiLinks mockApiLinks;

  @DisplayName("should list the articles of the main namespace linked from the page")
  @Test
  void internalLinksInMainNamespace()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindow();
    givenInternalLinks();

    // WHEN
    fireInternalLinks(mainWindow, "Paris", "Articles in main namespace");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> listWindow.getStage().getTitle()))
        .isEqualTo("Internal links in Paris");
    Assertions.assertThat(getPages(listWindow)).containsExactly("Bordeaux", "Marseille");
  }

  @DisplayName("should list the articles associated to the talk pages linked from the page")
  @Test
  void internalLinksWithTalkPagesConverted()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindow();
    givenInternalLinks();

    // WHEN
    fireInternalLinks(mainWindow, "Paris", "Articles associated to talk pages");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(getPages(listWindow)).containsExactly("Bordeaux", "Lyon", "Marseille");
  }

  @DisplayName("should list the pages of all namespaces linked from the page")
  @Test
  void internalLinksInAllNamespaces()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindow();
    givenInternalLinks();

    // WHEN
    fireInternalLinks(mainWindow, "Paris", "All articles");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(getPages(listWindow))
        .containsExactly(
            "Bordeaux", "Marseille", "Talk:Lyon", "User:Jane Doe", "User talk:John Doe");
  }

  @DisplayName("should warn when listing internal links without page name")
  @Test
  void internalLinksWithoutPage()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindow();

    // WHEN
    fireInternalLinks(mainWindow, " ", "All articles");

    // THEN
    Assertions.assertThat(closeAlert(mainWindow)).isEqualTo("The page name cannot be empty.");
  }

  private void givenInternalLinks() {
    mockApiLinks
        .givenRetrieveLinksByTitle(
            WIKI, List.of("Paris"), LinksQuery.emptyBuilder().limit(Limit.max()).build())
        .willReturn(
            List.of(
                new Page(
                    List.of(
                        new Link(CommonNamespaces.MAIN.id, "Marseille"),
                        new Link(CommonNamespaces.MAIN_TALK.id, "Talk:Lyon"),
                        new Link(CommonNamespaces.USER.id, "User:Jane Doe"),
                        new Link(CommonNamespaces.USER_TALK.id, "User talk:John Doe"),
                        new Link(CommonNamespaces.MAIN.id, "Bordeaux"),
                        new Link(CommonNamespaces.MAIN.id, "Marseille")),
                    false,
                    CommonNamespaces.MAIN.id,
                    681_159,
                    "Paris")));
  }

  private void fireInternalLinks(
      final JavaFxMainWindow mainWindow, final String pageName, final String itemText)
      throws InterruptedException, ExecutionException, TimeoutException {
    final MenuButton button =
        waitForJavaFx(() -> find(mainWindow, ByPagePanel.INTERNAL_LINKS_ID, MenuButton.class));
    selectPage(mainWindow, pageName);
    final MenuItem item =
        callOnJavaFx(
            () ->
                button.getItems().stream()
                    .filter(menuItem -> itemText.equals(menuItem.getText()))
                    .findFirst()
                    .orElseThrow());
    Platform.runLater(item::fire);
  }
}
