package org.wpcleaner.application.gui.javafx.recentchanges.options;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.List;
import java.util.Set;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.api.query.list.tags.Tag;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.application.gui.javafx.JavaFxImageLoader;
import org.wpcleaner.application.gui.javafx.core.control.NamespaceCheckComboBox;
import org.wpcleaner.application.gui.javafx.core.control.TagCheckComboBox;
import org.wpcleaner.application.gui.javafx.recentchanges.JavaFxRecentChangesWindowServices;

final class RecentChangesFilterForm extends GridPane {

  private final TextField nameField;
  private final NamespaceCheckComboBox namespaceCheckComboBox;
  private final TagCheckComboBox tagCheckComboBox;
  private final FilterTypeCheckComboBox typeCheckComboBox;
  private final TextArea usersArea;
  private final CheckBox rejectCheckBox;
  private final ComboBox<@Nullable Severity> severityComboBox;
  private final ToggleGroup subPagesGroup;
  private final HBox subPagesBox;

  RecentChangesFilterForm(
      final JavaFxRecentChangesWindowServices services,
      final JavaFxImageLoader imageLoader,
      @Nullable final RecentChangesFilter initialFilter) {
    super();
    final List<Namespace> availableNamespaces =
        services.namespaceRepository().getNamespaces(services.user().getCurrentUser().wiki());
    final List<Tag> availableTags =
        services.tagRepository().getTags(services.user().getCurrentUser().wiki());

    nameField = createNameField(initialFilter);
    namespaceCheckComboBox = createNamespaceCheckComboBox(availableNamespaces, initialFilter);
    tagCheckComboBox = createTagCheckComboBox(availableTags, initialFilter);
    typeCheckComboBox = createTypeCheckComboBox(initialFilter);
    usersArea = createUsersArea(initialFilter);
    rejectCheckBox = createRejectCheckBox(initialFilter);
    severityComboBox = createSeverityComboBox(imageLoader, initialFilter);
    subPagesGroup = new ToggleGroup();
    subPagesBox = createSubPagesBox(subPagesGroup, initialFilter);

    initialize();
  }

  private void initialize() {
    setHgap(10);
    setVgap(10);

    add(new Label(GT._T("Name:")), 0, 0);
    add(nameField, 1, 0);

    add(new Label(GT._T("Namespaces:")), 0, 1);
    add(namespaceCheckComboBox, 1, 1);

    add(new Label(GT._T("Tags:")), 0, 2);
    add(tagCheckComboBox, 1, 2);

    add(new Label(GT._T("Types:")), 0, 3);
    add(typeCheckComboBox, 1, 3);

    add(new Label(GT._T("Users:")), 0, 4);
    add(usersArea, 1, 4);

    add(new Label(GT._T("Reject:")), 0, 5);
    add(rejectCheckBox, 1, 5);

    add(new Label(GT._T("Severity:")), 0, 6);
    add(severityComboBox, 1, 6);

    add(new Label(GT._T("Sub-pages:")), 0, 7);
    add(subPagesBox, 1, 7);
  }

  boolean isNameBlank() {
    return nameField.getText().isBlank();
  }

  RecentChangesFilter getFilter() {
    final String name = nameField.getText().trim();
    final Set<Integer> namespaceSet =
        Set.copyOf(
            namespaceCheckComboBox.getCheckModel().getCheckedItems().stream()
                .map(Namespace::id)
                .toList());
    final Set<String> tagSet =
        Set.copyOf(
            tagCheckComboBox.getCheckModel().getCheckedItems().stream().map(Tag::name).toList());
    final Set<RecentChangesFilter.Type> typeSet =
        Set.copyOf(typeCheckComboBox.getCheckModel().getCheckedItems().stream().toList());
    final Set<String> userSet = getSelectedUsers();
    final boolean reject = rejectCheckBox.isSelected();
    final Severity severity = severityComboBox.getSelectionModel().getSelectedItem();
    final RecentChangesFilter.SubPages subPages =
        subPagesGroup.getSelectedToggle() != null
            ? (RecentChangesFilter.SubPages) subPagesGroup.getSelectedToggle().getUserData()
            : RecentChangesFilter.SubPages.BOTH;
    return new RecentChangesFilter(
        name, namespaceSet, reject, severity, tagSet, typeSet, userSet, subPages);
  }

  private TextField createNameField(@Nullable final RecentChangesFilter initialFilter) {
    final TextField field = new TextField();
    field.setPrefWidth(250);
    if (initialFilter != null) {
      field.setText(initialFilter.name());
    }
    return field;
  }

  private NamespaceCheckComboBox createNamespaceCheckComboBox(
      final List<Namespace> availableNamespaces,
      @Nullable final RecentChangesFilter initialFilter) {
    final NamespaceCheckComboBox comboBox = new NamespaceCheckComboBox();
    comboBox.setup(
        availableNamespaces, initialFilter != null ? initialFilter.namespace() : Set.of());
    return comboBox;
  }

  private TagCheckComboBox createTagCheckComboBox(
      final List<Tag> availableTags, @Nullable final RecentChangesFilter initialFilter) {
    final TagCheckComboBox comboBox = new TagCheckComboBox();
    comboBox.setup(availableTags, initialFilter != null ? initialFilter.tag() : null);
    return comboBox;
  }

  private FilterTypeCheckComboBox createTypeCheckComboBox(
      @Nullable final RecentChangesFilter initialFilter) {
    final FilterTypeCheckComboBox comboBox = new FilterTypeCheckComboBox();
    comboBox.setup(initialFilter != null ? initialFilter.type() : Set.of());
    return comboBox;
  }

  private CheckBox createRejectCheckBox(@Nullable final RecentChangesFilter initialFilter) {
    final CheckBox checkBox = new CheckBox();
    if (initialFilter != null) {
      checkBox.setSelected(initialFilter.reject());
    }
    return checkBox;
  }

  private ComboBox<@Nullable Severity> createSeverityComboBox(
      final JavaFxImageLoader imageLoader, @Nullable final RecentChangesFilter initialFilter) {
    final ComboBox<@Nullable Severity> comboBox = new ComboBox<>();
    comboBox.getItems().add(null);
    comboBox.getItems().addAll(Severity.values());
    comboBox.setCellFactory(_ -> new SeverityListCell(imageLoader));
    comboBox.setButtonCell(new SeverityListCell(imageLoader));
    comboBox.setMaxWidth(Double.MAX_VALUE);
    if (initialFilter != null) {
      comboBox.getSelectionModel().select(initialFilter.severity());
    } else {
      comboBox.getSelectionModel().select(null);
    }
    return comboBox;
  }

  private HBox createSubPagesBox(
      final ToggleGroup group, @Nullable final RecentChangesFilter initialFilter) {
    final RadioButton bothRadio = new RadioButton(GT._T("Both"));
    bothRadio.setToggleGroup(group);
    bothRadio.setUserData(RecentChangesFilter.SubPages.BOTH);

    final RadioButton topPagesRadio = new RadioButton(GT._T("Top pages"));
    topPagesRadio.setToggleGroup(group);
    topPagesRadio.setUserData(RecentChangesFilter.SubPages.TOP_PAGES);

    final RadioButton subPagesRadio = new RadioButton(GT._T("Sub-pages"));
    subPagesRadio.setToggleGroup(group);
    subPagesRadio.setUserData(RecentChangesFilter.SubPages.SUB_PAGES);

    final RecentChangesFilter.SubPages initialSubPages =
        initialFilter != null ? initialFilter.subPages() : RecentChangesFilter.SubPages.BOTH;
    switch (initialSubPages) {
      case BOTH -> bothRadio.setSelected(true);
      case TOP_PAGES -> topPagesRadio.setSelected(true);
      case SUB_PAGES -> subPagesRadio.setSelected(true);
    }
    return new HBox(10, bothRadio, topPagesRadio, subPagesRadio);
  }

  private TextArea createUsersArea(@Nullable final RecentChangesFilter initialFilter) {
    final TextArea area = new TextArea();
    area.setPrefRowCount(3);
    area.setPrefWidth(250);
    if (initialFilter != null && !initialFilter.user().isEmpty()) {
      area.setText(String.join("\n", initialFilter.user().stream().sorted().toList()));
    }
    return area;
  }

  boolean isRejectSelected() {
    return rejectCheckBox.isSelected();
  }

  @Nullable Severity getSelectedSeverity() {
    return severityComboBox.getSelectionModel().getSelectedItem();
  }

  Set<String> getSelectedUsers() {
    return Set.copyOf(
        usersArea.getText().lines().map(String::trim).filter(s -> !s.isBlank()).toList());
  }
}
