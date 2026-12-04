package org.wpcleaner.application.gui.javafx.core.pageanalysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javafx.scene.Scene;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.assertj.core.api.Assertions;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.wpcleaner.application.gui.GuiSpringBootTest;
import org.wpcleaner.application.gui.javafx.JavaFxTest;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.TextInput;

@GuiSpringBootTest
class TextInputSuggestionDialogTest extends JavaFxTest {

  private static final String QUESTION = "Description?";

  @Nullable private Stage stageToClose;

  @AfterEach
  void closeStage() throws ExecutionException, InterruptedException, TimeoutException {
    if (stageToClose != null) {
      runOnJavaFx(stageToClose::close);
    }
  }

  @DisplayName("should refuse a blank text or unauthorized characters and apply a valid text")
  @Test
  void refuseUnauthorizedText() throws ExecutionException, InterruptedException, TimeoutException {
    // GIVEN
    final TextInput textInput =
        new TextInput("Add a description...", QUESTION, "[[File:A.jpg|", "]]", "[]|=");
    final CheckError error = new CheckError(30, 0, 14, List.of(textInput));
    final List<String> replacements = new ArrayList<>();
    final List<String> headers = new ArrayList<>();
    final List<Boolean> disabledButtons = new ArrayList<>();
    final Stage stage = closeAfterTest(callOnJavaFx(TextInputSuggestionDialogTest::showStage));

    // WHEN
    runLaterOnJavaFx(
        () ->
            TextInputSuggestionDialog.input(
                stage, error, textInput, (_, replacement) -> replacements.add(replacement)));
    answerDialog(
        stage,
        dialogPane -> {
          for (final String value : List.of(" ", "a[b", "Une ville")) {
            typeText(dialogPane, TextInputSuggestionDialog.VALUE_ID, value);
            headers.add(dialogPane.getHeaderText());
            disabledButtons.add(dialogPane.lookupButton(ButtonType.OK).isDisable());
          }
        });

    // THEN
    Assertions.assertThat(headers)
        .containsExactly(
            QUESTION,
            QUESTION + "\nThe value cannot contain any of these characters: []|=",
            QUESTION);
    Assertions.assertThat(disabledButtons).containsExactly(true, true, false);
    Assertions.assertThat(callOnJavaFx(() -> replacements))
        .containsExactly("[[File:A.jpg|Une ville]]");
  }

  @DisplayName("should propose the default value, unless it contains unauthorized characters")
  @Test
  void proposeDefaultValue() throws ExecutionException, InterruptedException, TimeoutException {
    // GIVEN
    final TextInput authorized =
        new TextInput("Replace...", QUESTION, "{{Lien|fr=", "}}", "{}", "Paris");
    final TextInput unauthorized =
        new TextInput("Replace...", QUESTION, "{{Lien|fr=", "}}", "{}", "{{11e}} duc");
    final List<String> values = new ArrayList<>();
    final List<Optional<String>> replacements = new ArrayList<>();
    final Stage stage = closeAfterTest(callOnJavaFx(TextInputSuggestionDialogTest::showStage));

    // WHEN
    runLaterOnJavaFx(() -> replacements.add(TextInputSuggestionDialog.input(stage, authorized)));
    answerDialog(stage, dialogPane -> values.add(getValue(dialogPane)));
    runLaterOnJavaFx(() -> replacements.add(TextInputSuggestionDialog.input(stage, unauthorized)));
    answerDialog(
        stage,
        dialogPane -> {
          values.add(getValue(dialogPane));
          typeText(dialogPane, TextInputSuggestionDialog.VALUE_ID, "Lyon");
        });

    // THEN
    Assertions.assertThat(values).containsExactly("Paris", "");
    Assertions.assertThat(callOnJavaFx(() -> replacements))
        .containsExactly(Optional.of("{{Lien|fr=Paris}}"), Optional.of("{{Lien|fr=Lyon}}"));
  }

  private static String getValue(final DialogPane dialogPane) {
    return lookup(dialogPane, TextInputSuggestionDialog.VALUE_ID, TextField.class).getText();
  }

  private Stage closeAfterTest(final Stage stage) {
    stageToClose = stage;
    return stage;
  }

  private static Stage showStage() {
    final Stage stage = new Stage();
    stage.setScene(new Scene(new Pane(), 200, 100));
    stage.show();
    return stage;
  }
}
