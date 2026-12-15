package org.wpcleaner.application.gui.javafx.login;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.api.query.meta.siteinfo.SiteInfo;
import org.wpcleaner.api.progress.LongRunningTask;
import org.wpcleaner.api.progress.ProgressStep;
import org.wpcleaner.api.progress.ProgressTracker;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindow;

public final class WikiDefinitionWindow extends JavaFxWindow<JavaFxLoginWindowServices> {

  static final String CANCEL_ID = "cancel";
  static final String OK_ID = "ok";

  private final WikiDefinitionForm form;
  private final Consumer<WikiDefinition> onWikiAdded;

  public WikiDefinitionWindow(
      final JavaFxLoginWindowServices services,
      @Nullable final Stage owner,
      final Consumer<WikiDefinition> onWikiAdded) {
    super(services, owner);
    stage.initModality(Modality.WINDOW_MODAL);
    this.onWikiAdded = onWikiAdded;
    stage.setTitle(GT._T("Add wiki"));
    form = new WikiDefinitionForm(imageLoader);

    initialize();
    stage.show();
  }

  @Override
  public String getHelpPage() {
    return "Login";
  }

  @Override
  public String getName() {
    return "wikiDefinition";
  }

  @Override
  protected Scene createScene() {
    final StackPane root = new StackPane();
    final VBox mainContainer = new VBox(15);
    mainContainer.setPadding(new Insets(15, 15, 15, 15));
    mainContainer.setPrefWidth(400);

    form.builderTypeProperty()
        .addListener(
            (_, _, _) ->
                Platform.runLater(
                    () -> {
                      if (stage.getScene() != null) {
                        stage.sizeToScene();
                      }
                    }));

    final Button okButton = new Button(GT._T("OK"));
    okButton.setId(OK_ID);
    okButton.setDefaultButton(true);
    okButton.setOnAction(_ -> handleOk());

    final Button cancelButton = new Button(GT._T("Cancel"));
    cancelButton.setId(CANCEL_ID);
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
    final Optional<String> inputError = form.findInputError();
    if (inputError.isPresent()) {
      showError(inputError.get());
      return;
    }

    final WikiDefinition candidate = form.buildWikiDefinition();
    executeAsync(
        new ValidateWikiTask(candidate),
        _ -> onWikiValidated(candidate),
        e -> {
          final String message =
              Objects.requireNonNullElseGet(e.getMessage(), () -> e.getClass().getSimpleName());
          showError(GT._T("The wiki could not be reached or is invalid: %s", message));
        });
  }

  private void onWikiValidated(final WikiDefinition candidate) {
    services.knownDefinitions().addDefinition(candidate);
    onWikiAdded.accept(candidate);
    stage.close();
  }

  private final class ValidateWikiTask implements LongRunningTask<SiteInfo> {

    private final WikiDefinition wiki;

    ValidateWikiTask(final WikiDefinition wiki) {
      this.wiki = wiki;
    }

    @Override
    public SiteInfo call(final ProgressTracker tracker) {
      try (ProgressStep _ = tracker.start(GT._T("Checking wiki definition"))) {
        return services.apiSiteInfo().requestSiteInfo(wiki, List.of(), null, null, null);
      }
    }
  }
}
