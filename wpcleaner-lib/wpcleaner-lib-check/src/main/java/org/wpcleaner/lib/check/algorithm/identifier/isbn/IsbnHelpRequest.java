package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.comment.CommentBuilder;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.api.repository.configuration.ConfigurationCache;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.Replacement;

public final class IsbnHelpRequest {

  private static final int ISBN_FIELD = 1;
  private static final int REASON_FIELD = 2;
  private static final int FIRST_EXTRA_FIELD = 3;
  private static final char EQUAL = '=';
  private static final String REASON_SEPARATOR = " - ";
  private static final ConfigurationCache<IsbnHelpRequest> HELP_REQUESTS =
      new ConfigurationCache<>();

  private final List<List<String>> helpNeededTemplates;
  private final Optional<String> helpNeededComment;

  private IsbnHelpRequest(final WPCleanerConfiguration configuration) {
    this.helpNeededTemplates =
        configuration.getLines(WPCleanerParameter.ISBN_HELP_NEEDED_TEMPLATES).stream()
            .map(ConfigurationParser::splitLine)
            .filter(fields -> !fields.getFirst().isBlank())
            .toList();
    this.helpNeededComment = configuration.getString(WPCleanerParameter.ISBN_HELP_NEEDED_COMMENT);
  }

  public static IsbnHelpRequest of(final WPCleanerConfiguration configuration) {
    return HELP_REQUESTS.get(List.of(configuration), () -> new IsbnHelpRequest(configuration));
  }

  public List<Replacement> replacements(
      final IsbnElement isbn, final String isbnText, final Optional<String> reason) {
    final List<Replacement> replacements = new ArrayList<>();
    if (!isbn.isTemplateParameter()) {
      for (final List<String> fields : helpNeededTemplates) {
        replacements.add(new Replacement(buildTemplate(fields, isbn.value(), reason), false));
      }
    }
    helpNeededComment.ifPresent(
        comment ->
            replacements.add(
                new Replacement(
                    isbnText
                        + CommentBuilder.from(
                                comment + reason.map(REASON_SEPARATOR::concat).orElse(""))
                            .build(),
                    false)));
    return List.copyOf(replacements);
  }

  private static String buildTemplate(
      final List<String> fields, final String value, final Optional<String> reason) {
    int unnamedCount = 0;
    final String isbnName = field(fields, ISBN_FIELD);
    if (isbnName.isEmpty()) {
      unnamedCount++;
    }
    TemplateBuilder builder =
        TemplateBuilder.from(fields.getFirst())
            .withParameter(isbnName.isEmpty() ? Integer.toString(unnamedCount) : isbnName, value);
    final String reasonName = field(fields, REASON_FIELD);
    if (reason.isPresent() && !reasonName.isEmpty()) {
      builder = builder.withParameter(reasonName, reason.get());
    }
    for (final String extra :
        fields.subList(Math.min(FIRST_EXTRA_FIELD, fields.size()), fields.size())) {
      final int equalIndex = extra.indexOf(EQUAL);
      if (equalIndex < 0) {
        unnamedCount++;
        builder = builder.withParameter(Integer.toString(unnamedCount), extra);
      } else {
        builder =
            builder.withParameter(extra.substring(0, equalIndex), extra.substring(equalIndex + 1));
      }
    }
    return builder.build();
  }

  private static String field(final List<String> fields, final int index) {
    return index < fields.size() ? fields.get(index).trim() : "";
  }
}
