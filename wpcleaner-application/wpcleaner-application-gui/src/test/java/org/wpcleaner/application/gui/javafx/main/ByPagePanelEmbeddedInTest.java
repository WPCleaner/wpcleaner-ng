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
import org.wpcleaner.api.api.query.list.embeddedin.EmbeddedInQuery;
import org.wpcleaner.api.api.query.list.embeddedin.EmbeddingPage;
import org.wpcleaner.api.api.query.list.embeddedin.MockApiEmbeddedIn;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.pagelist.JavaFxPageListWindow;

@GuiSpringBootTest
class ByPagePanelEmbeddedInTest extends AbstractByPagePanelTest {

  @Autowired private MockApiEmbeddedIn mockApiEmbeddedIn;

  @DisplayName("should list the sorted pages embedding the template named without prefix")
  @Test
  void embeddedIn() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindowWithTemplateNamespace();
    givenEmbeddedIn("Modèle:Infobox");

    // WHEN
    fireEmbeddedIn(mainWindow, "Infobox");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> listWindow.getStage().getTitle()))
        .isEqualTo("Pages embedding Modèle:Infobox");
    Assertions.assertThat(getPages(listWindow))
        .containsExactly("Bastille", "Isère", "User:Jane Doe", "Modèle:Infobox Ville");
  }

  @DisplayName("should list the pages embedding the template named with its canonical prefix")
  @Test
  void embeddedInWithPrefix() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindowWithTemplateNamespace();
    givenEmbeddedIn("Modèle:Infobox");

    // WHEN
    fireEmbeddedIn(mainWindow, "Template:infobox");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> listWindow.getStage().getTitle()))
        .isEqualTo("Pages embedding Modèle:Infobox");
  }

  @DisplayName("should list the pages embedding a page of another namespace")
  @Test
  void embeddedInOtherNamespace()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindowWithTemplateNamespace();
    givenEmbeddedIn("User:Jane Doe/Signature");

    // WHEN
    fireEmbeddedIn(mainWindow, "User:jane Doe/Signature");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> listWindow.getStage().getTitle()))
        .isEqualTo("Pages embedding User:Jane Doe/Signature");
  }

  @DisplayName("should warn when listing pages embedding a template without template name")
  @Test
  void embeddedInWithoutTemplate()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindow();

    // WHEN
    fireEmbeddedIn(mainWindow, " ");

    // THEN
    Assertions.assertThat(closeAlert(mainWindow)).isEqualTo("The page name cannot be empty.");
  }

  private void givenEmbeddedIn(final String templateTitle) {
    mockApiEmbeddedIn
        .givenRetrieveEmbeddedInByTitle(
            WIKI, templateTitle, EmbeddedInQuery.emptyBuilder().limit(Limit.max()).build())
        .willReturn(
            List.of(
                embeddingPage(CommonNamespaces.TEMPLATE.id, "Modèle:Infobox Ville"),
                embeddingPage(CommonNamespaces.USER.id, "User:Jane Doe"),
                embeddingPage(CommonNamespaces.MAIN.id, "Isère"),
                embeddingPage(CommonNamespaces.MAIN.id, "Bastille"),
                embeddingPage(CommonNamespaces.MAIN.id, "Isère")));
  }

  private static EmbeddingPage embeddingPage(final int namespace, final String title) {
    return new EmbeddingPage(namespace, title.hashCode(), title);
  }

  private JavaFxMainWindow displayMainWindowWithTemplateNamespace()
      throws InterruptedException, ExecutionException, TimeoutException {
    return displayMainWindowWithNamespace(CommonNamespaces.TEMPLATE.id, "Template", "Modèle");
  }

  private void fireEmbeddedIn(final JavaFxMainWindow mainWindow, final String pageName)
      throws InterruptedException, ExecutionException, TimeoutException {
    fireButton(mainWindow, ByPagePanel.EMBEDDED_IN_ID, pageName);
  }
}
