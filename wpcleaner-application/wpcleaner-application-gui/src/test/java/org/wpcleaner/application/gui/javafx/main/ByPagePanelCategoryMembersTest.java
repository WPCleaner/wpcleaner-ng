package org.wpcleaner.application.gui.javafx.main;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMember;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMembersParameters;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMembersQuery;
import org.wpcleaner.api.api.query.list.categorymembers.MockApiCategoryMembers;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.pagelist.JavaFxPageListWindow;

@GuiSpringBootTest
class ByPagePanelCategoryMembersTest extends AbstractByPagePanelTest {

  @Autowired private MockApiCategoryMembers mockApiCategoryMembers;

  @DisplayName("should list the sorted pages and files of the category named without prefix")
  @Test
  void categoryMembers() throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindowWithCategoryNamespace();
    givenCategoryMembers("Catégorie:Grenoble");

    // WHEN
    fireCategoryMembers(mainWindow, "Grenoble");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> listWindow.getStage().getTitle()))
        .isEqualTo("Category members of Catégorie:Grenoble");
    Assertions.assertThat(getPages(listWindow))
        .containsExactly("Bastille", "Isère", "User:Jane Doe", "Fichier:Grenoble.jpg");
  }

  @DisplayName("should list the members of the category named with its canonical prefix")
  @Test
  void categoryMembersWithPrefix()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindowWithCategoryNamespace();
    givenCategoryMembers("Catégorie:Grenoble");

    // WHEN
    fireCategoryMembers(mainWindow, "Category:grenoble");
    final JavaFxPageListWindow listWindow = waitForPageListWindow();

    // THEN
    Assertions.assertThat(callOnJavaFx(() -> listWindow.getStage().getTitle()))
        .isEqualTo("Category members of Catégorie:Grenoble");
  }

  @DisplayName("should warn when listing category members without category name")
  @Test
  void categoryMembersWithoutCategory()
      throws InterruptedException, ExecutionException, TimeoutException {
    // GIVEN
    final JavaFxMainWindow mainWindow = displayMainWindow();

    // WHEN
    fireCategoryMembers(mainWindow, " ");

    // THEN
    Assertions.assertThat(closeAlert(mainWindow)).isEqualTo("The page name cannot be empty.");
  }

  private void givenCategoryMembers(final String categoryTitle) {
    mockApiCategoryMembers
        .givenRetrieveCategoryMembersByTitle(
            WIKI,
            categoryTitle,
            CategoryMembersQuery.emptyBuilder()
                .limit(Limit.max())
                .type(
                    Set.of(
                        CategoryMembersParameters.Type.FILE, CategoryMembersParameters.Type.PAGE))
                .build())
        .willReturn(
            List.of(
                categoryMember(CommonNamespaces.FILE.id, "Fichier:Grenoble.jpg"),
                categoryMember(CommonNamespaces.USER.id, "User:Jane Doe"),
                categoryMember(CommonNamespaces.MAIN.id, "Isère"),
                categoryMember(CommonNamespaces.MAIN.id, "Bastille"),
                categoryMember(CommonNamespaces.MAIN.id, "Isère")));
  }

  private static CategoryMember categoryMember(final int namespace, final String title) {
    return new CategoryMember(namespace, title.hashCode(), null, null, null, title, null);
  }

  private JavaFxMainWindow displayMainWindowWithCategoryNamespace()
      throws InterruptedException, ExecutionException, TimeoutException {
    return displayMainWindowWithNamespace(CommonNamespaces.CATEGORY.id, "Category", "Catégorie");
  }

  private void fireCategoryMembers(final JavaFxMainWindow mainWindow, final String pageName)
      throws InterruptedException, ExecutionException, TimeoutException {
    fireButton(mainWindow, ByPagePanel.CATEGORY_MEMBERS_ID, pageName);
  }
}
