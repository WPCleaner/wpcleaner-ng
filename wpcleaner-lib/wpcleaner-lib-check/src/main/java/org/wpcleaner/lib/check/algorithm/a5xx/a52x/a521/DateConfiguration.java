package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a521;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.TemplateGroups;
import org.wpcleaner.lib.check.configuration.TemplateParameterValues;

record DateConfiguration(List<TemplateDateFormats> templateFormats, List<String> months) {

  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String PARAMETER_TEMPLATE_GROUPS = "template_groups";
  private static final String PARAMETER_MONTHS = "months";
  private static final String FIELD_FORMATS = "formats";

  DateConfiguration {
    templateFormats = List.copyOf(templateFormats);
    months = List.copyOf(months);
  }

  static DateConfiguration of(
      final CheckAlgorithmConfiguration configuration,
      final WPCleanerConfiguration wpcleanerConfiguration) {
    final TemplateGroups groups =
        configuration
            .getTemplateGroups(PARAMETER_TEMPLATE_GROUPS)
            .merge(
                TemplateGroups.of(
                    wpcleanerConfiguration.getLines(WPCleanerParameter.TEMPLATE_GROUPS)));
    return new DateConfiguration(
        configuration
            .getTemplateParameterValues(PARAMETER_TEMPLATES, FIELD_FORMATS, groups)
            .stream()
            .map(TemplateDateFormats::of)
            .toList(),
        configuration.getStrings(PARAMETER_MONTHS).stream()
            .map(String::trim)
            .filter(month -> !month.isEmpty())
            .toList());
  }

  Map<PageTitle, Map<String, List<DateFormat>>> formatsByTemplate(final PageAnalysis analysis) {
    final Map<PageTitle, Map<String, List<DateFormat>>> formatsByTemplate = new HashMap<>();
    templateFormats.forEach(
        formats ->
            analysis
                .normalizeTitle(formats.template(), CommonNamespaces.TEMPLATE.id)
                .ifPresent(
                    title ->
                        formatsByTemplate
                            .computeIfAbsent(title, _ -> new HashMap<>())
                            .merge(
                                formats.parameter(),
                                formats.formats(),
                                (first, second) ->
                                    Stream.concat(first.stream(), second.stream()).toList())));
    return formatsByTemplate;
  }

  record TemplateDateFormats(String template, String parameter, List<DateFormat> formats) {

    TemplateDateFormats {
      formats = List.copyOf(formats);
    }

    private static TemplateDateFormats of(final TemplateParameterValues values) {
      return new TemplateDateFormats(
          values.template(),
          values.parameter(),
          values.values().stream().flatMap(format -> DateFormat.parse(format).stream()).toList());
    }
  }
}
