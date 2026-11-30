package org.wpcleaner.application.gui.javafx.core.pageanalysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import java.util.function.BiConsumer;
import javafx.beans.binding.Bindings;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Window;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.TextInput;

public final class TextInputSuggestionDialog extends TextInputDialog {

  public static final String VALUE_ID = "text-input-value";

  private TextInputSuggestionDialog(final Window owner, final TextInput textInput) {
    super(textInput.defaultValue());
    initOwner(owner);
    setTitle(textInput.label());
    getEditor().setId(VALUE_ID);
    headerTextProperty()
        .bind(
            Bindings.createStringBinding(
                () -> createHeader(textInput, getEditor().getText()), getEditor().textProperty()));
    getDialogPane()
        .lookupButton(ButtonType.OK)
        .disableProperty()
        .bind(
            Bindings.createBooleanBinding(
                () -> !textInput.isAuthorized(getEditor().getText()), getEditor().textProperty()));
  }

  static void input(
      final Window owner,
      final CheckError error,
      final TextInput textInput,
      final BiConsumer<CheckError, String> replacementAction) {
    input(owner, textInput).ifPresent(replacement -> replacementAction.accept(error, replacement));
  }

  public static Optional<String> input(final Window owner, final TextInput textInput) {
    return new TextInputSuggestionDialog(owner, textInput)
        .showAndWait()
        .map(textInput::replacement);
  }

  private static String createHeader(final TextInput textInput, final String value) {
    if (value.isBlank() || textInput.isAuthorized(value)) {
      return textInput.question();
    }
    return textInput.question()
        + "\n"
        + GT._T(
            "The value cannot contain any of these characters: %s",
            textInput.unauthorizedCharacters());
  }
}
