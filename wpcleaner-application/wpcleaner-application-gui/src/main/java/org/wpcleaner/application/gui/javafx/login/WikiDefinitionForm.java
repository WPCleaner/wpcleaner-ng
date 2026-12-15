package org.wpcleaner.application.gui.javafx.login;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.builder.FandomBuilder;
import org.wpcleaner.api.wiki.builder.WikiBuilder;
import org.wpcleaner.api.wiki.builder.WikibooksBuilder;
import org.wpcleaner.api.wiki.builder.WikipediaBuilder;
import org.wpcleaner.api.wiki.builder.WikiquoteBuilder;
import org.wpcleaner.api.wiki.builder.WikisourceBuilder;
import org.wpcleaner.api.wiki.builder.WikiversityBuilder;
import org.wpcleaner.api.wiki.builder.WikivoyageBuilder;
import org.wpcleaner.api.wiki.builder.WiktionaryBuilder;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.gui.javafx.JavaFxImageLoader;

final class WikiDefinitionForm extends VBox {

  static final String FAMILY_ID = "family";
  static final String LANGUAGE_ID = "language";
  static final String NAME_ID = "name";
  static final String SUBDOMAIN_ID = "subdomain";

  private final ComboBox<WikiBuilderType> builderTypeComboBox;
  private final TextField nameField;
  private final TextField languageField;
  private final TextField subdomainField;
  private final TextField mainHostField;
  private final TextField apiPathField;
  private final TextField indexPathField;
  private final TextField wikiPathField;
  private final TextField codeField;

  WikiDefinitionForm(final JavaFxImageLoader imageLoader) {
    super(10);
    builderTypeComboBox = new ComboBox<>();
    builderTypeComboBox.setId(FAMILY_ID);
    builderTypeComboBox.getItems().addAll(WikiBuilderType.values());
    builderTypeComboBox.getSelectionModel().select(WikiBuilderType.WIKIPEDIA);
    builderTypeComboBox.setCellFactory(_ -> new WikiBuilderTypeListCell(imageLoader));
    builderTypeComboBox.setButtonCell(new WikiBuilderTypeListCell(imageLoader));

    nameField = new TextField();
    nameField.setId(NAME_ID);
    languageField = new TextField();
    languageField.setId(LANGUAGE_ID);
    subdomainField = new TextField();
    subdomainField.setId(SUBDOMAIN_ID);
    mainHostField = new TextField();
    apiPathField = new TextField("/w/api.php");
    indexPathField = new TextField("/w/index.php");
    wikiPathField = new TextField("/wiki");
    codeField = new TextField();

    initialize();
  }

  private void initialize() {
    getChildren().add(createRow(GT._T("Wiki Family:"), builderTypeComboBox));
    getChildren().add(createRow(GT._T("Name:"), nameField));
    getChildren().add(createRow(GT._T("Language:"), languageField));
    getChildren().add(createRow(GT._T("Subdomain:"), subdomainField));
    getChildren().add(createRow(GT._T("Main Host:"), mainHostField));
    getChildren().add(createRow(GT._T("API Path:"), apiPathField));
    getChildren().add(createRow(GT._T("Index Path:"), indexPathField));
    getChildren().add(createRow(GT._T("Wiki Path:"), wikiPathField));
    getChildren().add(createRow(GT._T("Code:"), codeField));

    final BooleanBinding fandom =
        Bindings.createBooleanBinding(
            () -> builderTypeComboBox.getValue() == WikiBuilderType.FANDOM,
            builderTypeComboBox.valueProperty());

    final BooleanBinding generic =
        Bindings.createBooleanBinding(
            () -> builderTypeComboBox.getValue() == WikiBuilderType.GENERIC,
            builderTypeComboBox.valueProperty());

    subdomainField.visibleProperty().bind(fandom);
    subdomainField.managedProperty().bind(fandom);

    mainHostField.visibleProperty().bind(generic);
    mainHostField.managedProperty().bind(generic);

    apiPathField.visibleProperty().bind(generic);
    apiPathField.managedProperty().bind(generic);

    indexPathField.visibleProperty().bind(generic);
    indexPathField.managedProperty().bind(generic);

    wikiPathField.visibleProperty().bind(generic);
    wikiPathField.managedProperty().bind(generic);

    codeField.visibleProperty().bind(generic);
    codeField.managedProperty().bind(generic);
  }

  ObservableValue<WikiBuilderType> builderTypeProperty() {
    return builderTypeComboBox.valueProperty();
  }

  Optional<String> findInputError() {
    if (nameField.getText().isBlank()) {
      return Optional.of(GT._T("The name cannot be empty."));
    }

    if (subdomainField.isVisible()) {
      final String subdomain = subdomainField.getText().trim();
      if (subdomain.isEmpty()) {
        return Optional.of(GT._T("The subdomain cannot be empty."));
      }
    }
    if (mainHostField.isVisible()) {
      final String mainHost = mainHostField.getText().trim();
      if (mainHost.isEmpty()) {
        return Optional.of(GT._T("The main host cannot be empty."));
      }
    }
    if (builderTypeComboBox.getValue() != WikiBuilderType.FANDOM) {
      final String language = languageField.getText().trim();
      if (language.isEmpty()) {
        return Optional.of(GT._T("The language cannot be empty."));
      }
    }
    return Optional.empty();
  }

  WikiDefinition buildWikiDefinition() {
    final WikiBuilderType type = builderTypeComboBox.getValue();
    final String name = nameField.getText().trim();
    final String language = languageField.getText().trim();
    return switch (type) {
      case FANDOM -> buildFandom(name, language);
      case GENERIC -> buildGeneric(name, language);
      default -> buildWikimedia(type, name, language);
    };
  }

  private WikiDefinition buildFandom(final String name, final String language) {
    final String subdomain = subdomainField.getText().trim();
    if (language.isEmpty()) {
      return FandomBuilder.build(subdomain, name);
    } else {
      return FandomBuilder.build(subdomain, language, name);
    }
  }

  private WikiDefinition buildGeneric(final String name, final String language) {
    final String mainHost = mainHostField.getText().trim();
    final String apiPath = apiPathField.getText().trim();
    final String indexPath = indexPathField.getText().trim();
    final String wikiPath = wikiPathField.getText().trim();
    final String codeInput = codeField.getText().trim();

    final WikiBuilder builder = WikiBuilder.ltr(language, name, mainHost);
    if (!apiPath.isEmpty()) {
      builder.withApiPath(apiPath);
    }
    if (!indexPath.isEmpty()) {
      builder.withIndexPath(indexPath);
    }
    if (!wikiPath.isEmpty()) {
      builder.withWikiPath(wikiPath);
    }
    if (!codeInput.isEmpty()) {
      builder.withCode(codeInput);
    }
    return builder.build();
  }

  private WikiDefinition buildWikimedia(
      final WikiBuilderType type, final String name, final String language) {
    return switch (type) {
      case WIKIPEDIA -> WikipediaBuilder.ltr(language, name);
      case WIKIBOOKS -> WikibooksBuilder.ltr(language, name);
      case WIKIQUOTE -> WikiquoteBuilder.ltr(language, name);
      case WIKISOURCE -> WikisourceBuilder.ltr(language, name);
      case WIKIVERSITY -> WikiversityBuilder.ltr(language, name);
      case WIKIVOYAGE -> WikivoyageBuilder.ltr(language, name);
      case WIKTIONARY -> WiktionaryBuilder.ltr(language, name);
      default -> throw new IllegalStateException("Unexpected type: " + type);
    };
  }

  private HBox createRow(final String labelText, final Control control) {
    final Label label = new Label(labelText);
    label.setPrefWidth(120);
    label.setMinWidth(120);
    final HBox row = new HBox(10, label, control);
    HBox.setHgrow(control, Priority.ALWAYS);
    row.visibleProperty().bind(control.visibleProperty());
    row.managedProperty().bind(control.managedProperty());
    return row;
  }
}
