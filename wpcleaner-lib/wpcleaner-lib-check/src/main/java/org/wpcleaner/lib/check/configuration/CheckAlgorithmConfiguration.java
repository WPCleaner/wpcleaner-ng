package org.wpcleaner.lib.check.configuration;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;

public record CheckAlgorithmConfiguration(
    int number,
    Map<String, String> properties,
    Set<PageTitle> whitelist,
    @Nullable CheckAlgorithmParameters parameters) {

  private static final String PRIORITY = "prio";
  private static final String LINK = "link";
  private static final String LONG_DESCRIPTION = "desc";
  private static final String SHORT_DESCRIPTION = "head";
  private static final String WHITELIST = "whitelist";
  private static final String WHITELIST_PAGE = "whitelistpage";
  private static final int FIRST_ACTIVE_PRIORITY = 1;
  private static final int LAST_ACTIVE_PRIORITY = 4;
  private static final int BOT_ONLY_PRIORITY = 4;
  private static final String TEMPLATE_FIELD = "template";
  private static final String PARAMETERS_FIELD = "parameters";
  private static final String GROUP_FIELD = "group";

  public CheckAlgorithmConfiguration {
    properties = Map.copyOf(properties);
    whitelist = Set.copyOf(whitelist);
  }

  public CheckAlgorithmConfiguration(final int number, final Map<String, String> properties) {
    this(number, properties, Set.of(), null);
  }

  public CheckAlgorithmConfiguration withWhitelist(final Set<PageTitle> newWhitelist) {
    return new CheckAlgorithmConfiguration(number, properties, newWhitelist, parameters);
  }

  public CheckAlgorithmConfiguration withParameters(
      @Nullable final CheckAlgorithmParameters newParameters) {
    return new CheckAlgorithmConfiguration(number, properties, whitelist, newParameters);
  }

  public boolean isActive() {
    return getPriority()
        .filter(priority -> FIRST_ACTIVE_PRIORITY <= priority && priority <= LAST_ACTIVE_PRIORITY)
        .isPresent();
  }

  public boolean isBotOnly() {
    return getPriority().filter(priority -> priority == BOT_ONLY_PRIORITY).isPresent();
  }

  private Optional<Integer> getPriority() {
    return getProperty(PRIORITY)
        .filter(priority -> priority.chars().allMatch(Character::isDigit))
        .map(Integer::parseInt);
  }

  public Optional<String> shortDescription() {
    return getProperty(SHORT_DESCRIPTION);
  }

  public Optional<String> longDescription() {
    return getProperty(LONG_DESCRIPTION);
  }

  public Optional<String> link() {
    return getProperty(LINK);
  }

  public Optional<String> whitelistPage() {
    return getProperty(WHITELIST_PAGE);
  }

  public List<String> inlineWhitelist() {
    return getLines(WHITELIST);
  }

  public boolean isWhitelisted(final PageTitle title) {
    return whitelist.contains(title);
  }

  public boolean getBoolean(final String name) {
    return getBoolean(name, false);
  }

  public boolean getBoolean(final String name, final boolean defaultValue) {
    if (parameters != null) {
      return parameters.getBoolean(name).orElse(defaultValue);
    }
    return getProperty(name).map(Boolean::parseBoolean).orElse(defaultValue);
  }

  public List<String> getStrings(final String name) {
    if (parameters != null) {
      return parameters.getStrings(name);
    }
    return getLines(name).stream()
        .map(line -> ConfigurationParser.splitLine(line).getFirst())
        .toList();
  }

  public List<String> getUnsplitStrings(final String name) {
    if (parameters != null) {
      return parameters.getStrings(name);
    }
    return getLines(name);
  }

  public Optional<Integer> getInteger(final String name) {
    return getString(name).flatMap(CheckAlgorithmConfiguration::parseInteger);
  }

  public int getInteger(final String name, final int defaultValue) {
    return getInteger(name).orElse(defaultValue);
  }

  private static Optional<Integer> parseInteger(final String value) {
    try {
      return Optional.of(Integer.parseInt(value.strip()));
    } catch (final NumberFormatException _) {
      return Optional.empty();
    }
  }

  public Optional<String> getString(final String name) {
    if (parameters != null) {
      return parameters.getStrings(name).stream().findFirst().filter(value -> !value.isEmpty());
    }
    return getProperty(name);
  }

  public Set<String> getTemplateNames(
      final String templatesName, final String groupsName, final TemplateGroups groups) {
    if (parameters != null) {
      return Stream.concat(
              parameters.getStrings(templatesName).stream().map(String::trim),
              parameters.getStrings(groupsName).stream()
                  .flatMap(groupName -> groups.getGroupTemplateNames(groupName).stream()))
          .filter(name -> !name.isEmpty())
          .collect(Collectors.toSet());
    }
    return getStrings(templatesName).stream()
        .flatMap(names -> groups.getTemplateNames(names).stream())
        .collect(Collectors.toSet());
  }

  public TemplateParameters getTemplateParameters(
      final String templatesName, final String parametersName) {
    if (parameters != null) {
      return TemplateParameters.of(
          parameters.getObjects(templatesName).stream()
              .flatMap(object -> object.getStrings(TEMPLATE_FIELD).stream())
              .toList(),
          parameters.getObjects(parametersName).stream()
              .flatMap(
                  object ->
                      object.getStrings(TEMPLATE_FIELD).stream()
                          .map(
                              template -> Map.entry(template, object.getStrings(PARAMETERS_FIELD))))
              .toList());
    }
    final List<List<String>> lines =
        getLines(templatesName).stream().map(ConfigurationParser::splitLine).toList();
    return TemplateParameters.of(
        lines.stream().filter(line -> line.size() == 1).map(List::getFirst).toList(),
        lines.stream()
            .filter(line -> line.size() > 1)
            .map(line -> Map.entry(line.getFirst(), line.subList(1, line.size())))
            .toList());
  }

  public TemplateParameters getTemplateParameters(final String name) {
    if (parameters == null) {
      return getTemplateParameters(name, name);
    }
    final List<CheckAlgorithmParameters> objects = parameters.getObjects(name);
    return TemplateParameters.of(
        objects.stream()
            .filter(object -> object.getStrings(PARAMETERS_FIELD).isEmpty())
            .flatMap(object -> object.getStrings(TEMPLATE_FIELD).stream())
            .toList(),
        objects.stream()
            .flatMap(
                object ->
                    object.getStrings(TEMPLATE_FIELD).stream()
                        .map(template -> Map.entry(template, object.getStrings(PARAMETERS_FIELD))))
            .toList());
  }

  public Map<String, List<String>> getTemplateParameterLists(
      final String name, final TemplateGroups groups) {
    return getTemplateLists(name, PARAMETERS_FIELD, groups);
  }

  public Map<String, List<String>> getTemplateLists(
      final String name, final String listField, final TemplateGroups groups) {
    final Map<String, List<String>> parameterLists = new LinkedHashMap<>();
    if (parameters != null) {
      parameters
          .getObjects(name)
          .forEach(
              object ->
                  Stream.concat(
                          object.getStrings(TEMPLATE_FIELD).stream(),
                          object.getStrings(GROUP_FIELD).stream()
                              .flatMap(group -> groups.getGroupTemplateNames(group).stream()))
                      .forEach(
                          template ->
                              addParameters(
                                  parameterLists, template, object.getStrings(listField))));
    } else {
      getLines(name).stream()
          .map(ConfigurationParser::splitLine)
          .forEach(
              line ->
                  groups
                      .getTemplateNames(line.getFirst())
                      .forEach(
                          template ->
                              addParameters(
                                  parameterLists, template, line.subList(1, line.size()))));
    }
    return Map.copyOf(parameterLists);
  }

  public List<TemplateParameterValues> getTemplateParameterValues(
      final String name, final String valuesField, final TemplateGroups groups) {
    if (parameters != null) {
      return parameters.getObjects(name).stream()
          .flatMap(
              object ->
                  toTemplateParameterValues(
                      Stream.concat(
                              object.getStrings(TEMPLATE_FIELD).stream(),
                              object.getStrings(GROUP_FIELD).stream()
                                  .flatMap(group -> groups.getGroupTemplateNames(group).stream()))
                          .toList(),
                      object.getStrings(PARAMETERS_FIELD),
                      object.getStrings(valuesField)))
          .toList();
    }
    return getLines(name).stream()
        .map(ConfigurationParser::splitLine)
        .filter(line -> line.size() > 2)
        .flatMap(
            line ->
                toTemplateParameterValues(
                    List.copyOf(groups.getTemplateNames(line.getFirst())),
                    List.of(line.get(1)),
                    line.subList(2, line.size())))
        .toList();
  }

  private static Stream<TemplateParameterValues> toTemplateParameterValues(
      final List<String> templates,
      final List<String> templateParameters,
      final List<String> values) {
    final List<String> trimmedValues =
        values.stream().map(String::trim).filter(value -> !value.isEmpty()).toList();
    if (trimmedValues.isEmpty()) {
      return Stream.empty();
    }
    return templates.stream()
        .map(String::trim)
        .filter(template -> !template.isEmpty())
        .flatMap(
            template ->
                templateParameters.stream()
                    .map(String::trim)
                    .filter(parameter -> !parameter.isEmpty())
                    .map(
                        parameter ->
                            new TemplateParameterValues(template, parameter, trimmedValues)));
  }

  private static void addParameters(
      final Map<String, List<String>> parameterLists,
      final String template,
      final List<String> templateParameters) {
    final String trimmedTemplate = template.trim();
    final List<String> trimmedParameters =
        templateParameters.stream()
            .map(String::trim)
            .filter(parameter -> !parameter.isEmpty())
            .toList();
    if (trimmedTemplate.isEmpty() || trimmedParameters.isEmpty()) {
      return;
    }
    parameterLists.merge(
        trimmedTemplate,
        trimmedParameters,
        (first, second) -> Stream.concat(first.stream(), second.stream()).toList());
  }

  public List<TemplateDefinition> getTemplateDefinitions(
      final String name, final List<String> fields) {
    if (parameters != null) {
      return parameters.getObjects(name).stream()
          .flatMap(
              object ->
                  object.getStrings(TEMPLATE_FIELD).stream()
                      .flatMap(
                          template ->
                              TemplateDefinition.of(
                                  template,
                                  fields,
                                  fields.stream()
                                      .map(
                                          field ->
                                              object.getStrings(field).stream()
                                                  .findFirst()
                                                  .orElse(""))
                                      .toList())
                                  .stream()))
          .toList();
    }
    return getLines(name).stream()
        .map(ConfigurationParser::splitLine)
        .flatMap(
            line ->
                TemplateDefinition.of(line.getFirst(), fields, line.subList(1, line.size()))
                    .stream())
        .toList();
  }

  public List<Map<String, String>> getFieldValues(final String name, final List<String> fields) {
    return getFieldLists(name, fields).stream()
        .map(CheckAlgorithmConfiguration::toFieldValues)
        .toList();
  }

  public List<Map<String, List<String>>> getFieldLists(
      final String name, final List<String> fields) {
    if (parameters != null) {
      return parameters.getObjects(name).stream()
          .map(object -> toFieldLists(fields, fields.stream().map(object::getStrings).toList()))
          .toList();
    }
    return getLines(name).stream()
        .map(line -> ConfigurationParser.splitLine(line, fields.size()))
        .map(elements -> toFieldLists(fields, elements.stream().map(List::of).toList()))
        .toList();
  }

  private static Map<String, String> toFieldValues(final Map<String, List<String>> fieldLists) {
    return fieldLists.entrySet().stream()
        .collect(
            Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue().getFirst()));
  }

  private static Map<String, List<String>> toFieldLists(
      final List<String> fields, final List<List<String>> values) {
    final Map<String, List<String>> fieldLists = new LinkedHashMap<>();
    for (int index = 0; index < Math.min(fields.size(), values.size()); index++) {
      final List<String> value = values.get(index);
      if (!value.isEmpty()) {
        fieldLists.put(fields.get(index), value);
      }
    }
    return Map.copyOf(fieldLists);
  }

  public TemplateGroups getTemplateGroups(final String name) {
    if (parameters != null) {
      return TemplateGroups.of(parameters.getStringLists(name));
    }
    return TemplateGroups.of(getLines(name));
  }

  public TemplateGroups getTemplateGroups(
      final String name, final WPCleanerConfiguration wpcleanerConfiguration) {
    return getTemplateGroups(name).merge(TemplateGroups.of(wpcleanerConfiguration));
  }

  public List<String> getLines(final String name) {
    return getProperty(name).map(ConfigurationParser::toLines).orElse(List.of());
  }

  public Optional<String> getProperty(final String name) {
    return Optional.ofNullable(properties.get(name)).filter(value -> !value.isEmpty());
  }
}
