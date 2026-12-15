package org.wpcleaner.application.gui.javafx.main;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.prop.linkshere.LinkHere;
import org.wpcleaner.api.api.query.prop.linkshere.LinksHereQuery;
import org.wpcleaner.api.api.query.prop.linkshere.MockApiLinksHere;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.pagelist.JavaFxPageListWindow;

@GuiSpringBootTest
class ByPagePanelWhatLinksHereTest extends AbstractByPagePanelTest {

  @Autowired private MockApiLinksHere mockApiLinksHere;

  @DisplayName("should list the sorted pages of all namespaces linking to the page")
  @Test
  void whatLinksHere() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindow();
    mockApiLinksHere
        .givenRetrieveLinksHereByTitle(
            WIKI, List.of("Paris"), LinksHereQuery.emptyBuilder().limit(Limit.max()).build())
        .willReturn(
            List.of(
                new org.wpcleaner.api.api.query.prop.linkshere.Page(
                    List.of(
                        new LinkHere(CommonNamespaces.USER.id, 3, false, "User:Jane Doe"),
                        new LinkHere(CommonNamespaces.MAIN.id, 1, false, "Marseille"),
                        new LinkHere(CommonNamespaces.MAIN_TALK.id, 4, false, "Talk:Lyon"),
                        new LinkHere(CommonNamespaces.MAIN.id, 2, true, "Bordeaux")),
                    false,
                    CommonNamespaces.MAIN.id,
                    681_159,
                    "Paris")));

    // WHEN
    fireWhatLinksHere(mainWindow, "Paris");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> listWindow.getStage().getTitle()))
        .isEqualTo("Links to Paris");
    Assertions.assertThat(getPages(listWindow))
        .containsExactly("Bordeaux", "Marseille", "Talk:Lyon", "User:Jane Doe");
  }

  @DisplayName("should warn when listing what links here without page name")
  @Test
  void whatLinksHereWithoutPage()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindow();

    // WHEN
    fireWhatLinksHere(mainWindow, " ");

    // THEN
    Assertions.assertThat(closeAlert(mainWindow)).isEqualTo("The page name cannot be empty.");
  }

  private void fireWhatLinksHere(final JavaFxMainWindow mainWindow, final String pageName)
      throws InterruptedException, ExecutionException, TimeoutException {
    fireButton(mainWindow, ByPagePanel.WHAT_LINKS_HERE_ID, pageName);
  }
}
