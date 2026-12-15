package org.wpcleaner.application.gui.javafx.recentchanges.options;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.api.query.list.recentchanges.RecentChangesParameters;
import org.wpcleaner.api.api.query.list.tags.Tag;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.application.gui.javafx.core.control.NamespaceCheckComboBox;
import org.wpcleaner.application.gui.javafx.recentchanges.JavaFxRecentChangesWindowServices;

final class RecentChangesOptionsForm extends GridPane {

  private final TextField nameField;
  private final NamespaceCheckComboBox namespaceComboBox;
  private final ShowCheckComboBox showComboBox;
  private final ComboBox<@Nullable String> tagField;
  private final TypeCheckComboBox typeComboBox;
  private final CheckBox topOnlyCheckbox;
  private final RecentChangesFilterListView filtersListView;

  RecentChangesOptionsForm(
      final JavaFxRecentChangesWindowServices services,
      final Stage stage,
      final RecentChangesOptions initialOptions) {
    super();
    final List<Namespace> availableNamespaces =
        services.namespaceRepository().getNamespaces(services.user().getCurrentUser().wiki());
    final List<Tag> availableTags =
        services.tagRepository().getTags(services.user().getCurrentUser().wiki());

    nameField = createNameField(initialOptions);
    namespaceComboBox = createNamespaceComboBox(availableNamespaces, initialOptions);
    showComboBox = createShowComboBox(initialOptions);
    tagField = createTagComboBox(availableTags, initialOptions);
    typeComboBox = createTypeComboBox(initialOptions);
    topOnlyCheckbox = createTopOnlyCheckbox(initialOptions);

    final ToolBar filtersToolBar = new ToolBar();
    filtersListView = new RecentChangesFilterListView(services, stage, filtersToolBar);
    filtersListView.getItems().addAll(initialOptions.filters());

    initialize(new VBox(5, filtersListView, filtersToolBar));
  }

  private void initialize(final VBox filtersBox) {
    setHgap(10);
    setVgap(10);

    add(new Label(GT._T("Name:")), 0, 0);
    add(nameField, 1, 0);

    add(new Label(GT._T("Namespace:")), 0, 1);
    add(namespaceComboBox, 1, 1);

    add(new Label(GT._T("Show:")), 0, 2);
    add(showComboBox, 1, 2);

    add(new Label(GT._T("Tag:")), 0, 3);
    add(tagField, 1, 3);

    add(new Label(GT._T("Type:")), 0, 4);
    add(typeComboBox, 1, 4);

    add(new Label(GT._T("Top only:")), 0, 5);
    add(topOnlyCheckbox, 1, 5);

    add(new Label(GT._T("Filters:")), 0, 6);
    add(filtersBox, 1, 6);
  }

  boolean isNameBlank() {
    return nameField.getText().isBlank();
  }

  RecentChangesOptions getOptions() {
    final String name = nameField.getText().trim();
    final Set<Integer> namespaceSet =
        namespaceComboBox.getCheckModel().getCheckedItems().stream()
            .map(Namespace::id)
            .collect(Collectors.toUnmodifiableSet());
    final Set<RecentChangesParameters.Show> showSet =
        showComboBox.getCheckModel().getCheckedItems().stream()
            .collect(Collectors.toUnmodifiableSet());
    final String selectedTag = tagField.getSelectionModel().getSelectedItem();
    final String tag = (selectedTag == null || selectedTag.isEmpty()) ? null : selectedTag;
    final Set<RecentChangesParameters.Type> typeSet =
        typeComboBox.getCheckModel().getCheckedItems().stream()
            .collect(Collectors.toUnmodifiableSet());
    final boolean topOnly = topOnlyCheckbox.isSelected();
    final List<@Nullable RecentChangesFilter> filterList =
        new ArrayList<>(filtersListView.getItems());
    return new RecentChangesOptions(
        name, namespaceSet, showSet, tag, typeSet, topOnly, List.copyOf(filterList));
  }

  private TextField createNameField(final RecentChangesOptions initialOptions) {
    final TextField field = new TextField();
    field.setPrefWidth(250);
    field.setText(initialOptions.name());
    return field;
  }

  private NamespaceCheckComboBox createNamespaceComboBox(
      final List<Namespace> availableNamespaces, final RecentChangesOptions initialOptions) {
    final NamespaceCheckComboBox comboBox = new NamespaceCheckComboBox();
    comboBox.setup(availableNamespaces, initialOptions.namespace());
    return comboBox;
  }

  private ShowCheckComboBox createShowComboBox(final RecentChangesOptions initialOptions) {
    final ShowCheckComboBox comboBox = new ShowCheckComboBox();
    comboBox.setup(initialOptions.show());
    return comboBox;
  }

  private ComboBox<@Nullable String> createTagComboBox(
      final List<Tag> availableTags, final RecentChangesOptions initialOptions) {
    final ComboBox<@Nullable String> comboBox = new ComboBox<>();
    final List<String> tagNames = new ArrayList<>();
    tagNames.add("");
    for (final Tag tag : availableTags) {
      tagNames.add(tag.name());
    }
    comboBox.getItems().addAll(tagNames);
    comboBox.getSelectionModel().select("");
    if (initialOptions.tag() != null) {
      comboBox.getSelectionModel().select(initialOptions.tag());
    }
    return comboBox;
  }

  private TypeCheckComboBox createTypeComboBox(final RecentChangesOptions initialOptions) {
    final TypeCheckComboBox comboBox = new TypeCheckComboBox();
    comboBox.setup(initialOptions.type());
    return comboBox;
  }

  private CheckBox createTopOnlyCheckbox(final RecentChangesOptions initialOptions) {
    final CheckBox checkBox = new CheckBox();
    checkBox.setSelected(initialOptions.topOnly());
    return checkBox;
  }
}
