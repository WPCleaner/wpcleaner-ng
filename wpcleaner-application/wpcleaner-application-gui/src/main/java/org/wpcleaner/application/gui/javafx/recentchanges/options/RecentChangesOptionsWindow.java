package org.wpcleaner.application.gui.javafx.recentchanges.options;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Objects;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindow;
import org.wpcleaner.application.gui.javafx.recentchanges.JavaFxRecentChangesWindowServices;

public final class RecentChangesOptionsWindow
    extends JavaFxWindow<JavaFxRecentChangesWindowServices> {

  static final String OK_ID = "ok";

  private final RecentChangesOptionsForm form;
  private final Consumer<RecentChangesOptions> onOptionsValidated;

  public RecentChangesOptionsWindow(
      final JavaFxRecentChangesWindowServices services,
      final Stage owner,
      final RecentChangesOptions initialOptions,
      final Consumer<RecentChangesOptions> onOptionsValidated) {
    super(services, owner);
    stage.initModality(Modality.WINDOW_MODAL);
    this.onOptionsValidated = Objects.requireNonNull(onOptionsValidated);
    stage.setTitle(GT._T("Recent changes options"));

    form = new RecentChangesOptionsForm(services, stage, initialOptions);

    initialize();
    stage.show();
  }

  @Override
  public String getHelpPage() {
    return "Recent changes";
  }

  @Override
  public String getName() {
    return "recentChangesOptions";
  }

  @Override
  protected Scene createScene() {
    final StackPane root = new StackPane();
    final VBox mainContainer = new VBox(15);
    mainContainer.setPadding(new Insets(15, 15, 15, 15));

    final Button okButton = new Button(GT._T("OK"));
    okButton.setId(OK_ID);
    okButton.setDefaultButton(true);
    okButton.setOnAction(_ -> handleOk());

    final Button cancelButton = new Button(GT._T("Cancel"));
    cancelButton.setCancelButton(true);
    cancelButton.setOnAction(_ -> stage.close());

    final HBox buttons = new HBox(10, okButton, cancelButton);
    buttons.setAlignment(Pos.CENTER_RIGHT);

    mainContainer.getChildren().addAll(form, buttons);

    form.disableProperty().bind(loading);
    buttons.disableProperty().bind(loading);

    root.getChildren().addAll(mainContainer, progressOverlay);
    return new Scene(root);
  }

  private void handleOk() {
    if (form.isNameBlank()) {
      showError(GT._T("The option name cannot be empty or blank."));
      return;
    }
    onOptionsValidated.accept(form.getOptions());
    stage.close();
  }
}
