package org.wpcleaner.api.repository.configuration;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public enum WPCleanerParameter {
  ABBREVIATIONS("general_abbreviations", true, true, true),
  ACCEPT_THIS_AS_WRITTEN_PREFIX("accept_this_as_written_prefix", false, true, false),
  ACCEPT_THIS_AS_WRITTEN_SUFFIX("accept_this_as_written_suffix", false, true, false),
  ANCHOR_TEMPLATES("general_anchor_templates", true, true, true),
  APOSTROPHE_TEMPLATE("general_apostrophe_template", true, true, false),
  AUTO_ACTIVE("auto_active", true, true, false),
  AUTO_CR_BEFORE_CATEGORY("auto_cr_before_category", true, true, false),
  AUTO_CR_BETWEEN_CATEGORY("auto_cr_between_category", true, true, false),
  AUTO_CR_DEFAULTSORT_CATEGORY("auto_cr_defaultsort_category", true, true, false),
  AUTO_LANGLINK_AFTER_CATEGORY("auto_langlink_after_category", true, true, false),
  AUTO_LINK_DEFAULTSORT_CATEGORY("auto_link_defaultsort_category", true, true, false),
  AUTO_SPACE_AROUND_TITLE("auto_space_around_title", true, true, false),
  CHECK_WIKI_COMMENT("check_wiki_comment", true, false, false),
  CHECK_WIKI_PROJECT_PAGE("check_wiki_project_page", true, false, false),
  CHECK_WIKI_TRANSLATION_PAGE("check_wiki_translation_page", true, false, false),
  CLOSE_SELF_CLOSING_TAGS("close_self_closing_tags", true, false, false),
  DEFAULTSORT("general_defaultsort", true, true, false),
  ISBN_CHECK_EAN("isbn_check_ean", true, true, false),
  ISBN_HELP_NEEDED_COMMENT("general_isbn_help_needed_comment", true, true, false),
  ISBN_HELP_NEEDED_TEMPLATES("general_isbn_help_needed_templates", true, true, true),
  ISBN_IGNORE_INCORRECT_TEMPLATES("isbn_ignore_incorrect_templates", true, true, true),
  ISBN_IGNORE_TEMPLATES("isbn_ignore_templates", true, true, true),
  ISBN_INTERWIKIS("general_isbn_interwikis", true, true, true),
  ISBN_SPECIAL_VALUES("isbn_special_values", true, true, true),
  ISBN_TEMPLATES("general_isbn_templates", true, true, true),
  ISSN_AUTO_DASH_TEMPLATES("issn_auto_dash_templates", true, true, true),
  ISSN_AUTO_FORMAT_TEMPLATES("issn_auto_format_templates", true, true, true),
  ISSN_HELP_NEEDED_COMMENT("general_issn_help_needed_comment", true, true, false),
  ISSN_HELP_NEEDED_TEMPLATES("general_issn_help_needed_templates", true, true, true),
  ISSN_IGNORE_INCORRECT_TEMPLATES("issn_ignore_incorrect_templates", true, true, true),
  ISSN_IGNORE_TEMPLATES("issn_ignore_templates", true, true, true),
  ISSN_SPECIAL_VALUES("issn_special_values", true, true, true),
  ISSN_TEMPLATES("general_issn_templates", true, true, true),
  MAGIC_LINKS_IGNORE_PARAMETERS("general_magic_links_ignore_parameters", true, true, true),
  PMID_IGNORE_TEMPLATES("pmid_ignore_templates", true, true, true),
  PMID_INTERWIKIS("general_pmid_interwikis", true, true, true),
  PMID_TEMPLATES("general_pmid_templates", true, true, true),
  REF_OTHER_SEPARATORS("general_ref_other_separators", true, true, true),
  REF_SEPARATOR("general_ref_separator", true, true, false),
  REFERENCES_TEMPLATES("general_references_templates", true, true, true),
  RFC_IGNORE_TEMPLATES("rfc_ignore_templates", true, true, true),
  RFC_INTERWIKIS("general_rfc_interwikis", true, true, true),
  RFC_TEMPLATES("general_rfc_templates", true, true, true),
  TEMPLATE_GROUPS("general_template_groups", true, true, true);

  public final String value;
  private final boolean general;
  private final boolean user;
  private final boolean combined;

  WPCleanerParameter(
      final String value, final boolean general, final boolean user, final boolean combined) {
    this.value = value;
    this.general = general;
    this.user = user;
    this.combined = combined;
  }

  Optional<String> getString(
      final Map<String, String> generalProperties, final Map<String, String> userProperties) {
    return getValue(user, userProperties).or(() -> getValue(general, generalProperties));
  }

  List<String> getLines(
      final Map<String, String> generalProperties, final Map<String, String> userProperties) {
    if (!combined) {
      return getString(generalProperties, userProperties)
          .map(ConfigurationParser::toLines)
          .orElse(List.of());
    }
    return Stream.of(getValue(general, generalProperties), getValue(user, userProperties))
        .flatMap(Optional::stream)
        .flatMap(propertyValue -> ConfigurationParser.toLines(propertyValue).stream())
        .toList();
  }

  private Optional<String> getValue(final boolean allowed, final Map<String, String> properties) {
    return Optional.ofNullable(allowed ? properties.get(value) : null)
        .filter(propertyValue -> !propertyValue.isEmpty());
  }
}
