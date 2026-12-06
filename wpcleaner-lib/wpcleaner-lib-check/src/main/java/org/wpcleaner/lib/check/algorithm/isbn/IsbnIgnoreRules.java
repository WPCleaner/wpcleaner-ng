package org.wpcleaner.lib.check.algorithm.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;

public final class IsbnIgnoreRules {

  private static final String FUNCTION_INVOKE = "invoke";
  private static final Pattern COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);

  private final PageAnalysis analysis;
  private final String acceptPrefix;
  private final String acceptSuffix;

  public IsbnIgnoreRules(final PageAnalysis analysis, final WPCleanerConfiguration configuration) {
    this.analysis = analysis;
    this.acceptPrefix =
        configuration.getString(WPCleanerParameter.ACCEPT_THIS_AS_WRITTEN_PREFIX).orElse("");
    this.acceptSuffix =
        configuration.getString(WPCleanerParameter.ACCEPT_THIS_AS_WRITTEN_SUFFIX).orElse("");
  }

  public boolean isIgnored(final IsbnElement isbn) {
    return isIgnored(isbn.begin(), isbn.template());
  }

  public boolean isIgnored(final int begin, final @Nullable TemplateElement template) {
    if (template == null) {
      return Innermost.find(analysis.getFunctions(), begin)
          .filter(function -> FUNCTION_INVOKE.equals(function.magicWord()))
          .isPresent();
    }
    final Optional<TemplateParameter> parameter = IsbnValues.findParameter(template, begin);
    if (parameter.isEmpty()) {
      return false;
    }
    return isAcceptedAsWritten(parameter.get())
        || hasFunctionInTemplatePage(template, parameter.get());
  }

  private boolean isAcceptedAsWritten(final TemplateParameter parameter) {
    if (acceptPrefix.isEmpty() || acceptSuffix.isEmpty()) {
      return false;
    }
    final String value = COMMENT.matcher(parameter.value()).replaceAll("").trim();
    return value.startsWith(acceptPrefix) && value.endsWith(acceptSuffix);
  }

  private boolean hasFunctionInTemplatePage(
      final TemplateElement template, final TemplateParameter parameter) {
    return analysis.getPageTitle().namespace() == CommonNamespaces.TEMPLATE.id
        && analysis.getFunctions().stream()
            .anyMatch(
                function ->
                    parameter.begin() <= function.begin()
                        && function.begin() < parameter.end()
                        && Innermost.find(analysis.getTemplates(), function.begin())
                            .filter(template::equals)
                            .isPresent());
  }
}
