package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a081;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TextInput;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm081Test {

  private static final int ALGORITHM = 81;
  private static final String REFERENCES_TEMPLATES = "Références|groupe,group";
  private static final String UNAUTHORIZED_CHARACTERS = "[]\"<>";

  @Autowired private CheckAlgorithm081 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
    givenReferencesTemplates(REFERENCES_TEMPLATES);
  }

  @DisplayName("should replace the duplicates of a named reference by a short reference")
  @Test
  void replaceDuplicatesOfNamedReference() {
    // GIVEN
    final String kept = "<ref name=\"a\">Livre</ref>";
    final String unnamed = "<ref>Livre</ref>";
    final String sameName = "<ref name=\"a\"> Livre </ref>";
    final String text =
        "Texte" + unnamed + " et" + kept + " puis" + sameName + "<ref>Autre</ref><ref name=\"a\"/>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    final RelatedArea keptArea =
        new RelatedArea(
            text.indexOf(kept), text.indexOf(kept) + kept.length(), GT._T("Kept reference"));
    Assertions.assertThat(errors)
        .containsExactly(
            shortReference(text, unnamed, "<ref name=\"a\" />", true, keptArea),
            shortReference(text, sameName, "<ref name=\"a\" />", true, keptArea));
  }

  @DisplayName("should not fix automatically without references templates or in user pages")
  @Test
  void fixManuallyWithoutReferencesTemplatesOrInUserPages() {
    // GIVEN
    final String text = "<ref name=\"a\">Livre</ref><ref>Livre</ref>";

    // WHEN
    final List<CheckError> userErrors = analyze("Utilisateur:Paris", text);
    givenReferencesTemplates("");
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(List.of(userErrors, errors))
        .allSatisfy(
            pageErrors ->
                Assertions.assertThat(pageErrors)
                    .flatExtracting(CheckError::replacements)
                    .containsExactly(new Replacement("<ref name=\"a\" />", false)));
  }

  @DisplayName("should not report different references or talk pages")
  @Test
  void ignoreDifferentReferencesAndTalkPages() {
    // GIVEN
    final String duplicates = "<ref>Livre</ref><ref>Livre</ref>";
    final String different =
        "<ref>Livre</ref><ref>Livre 2</ref><ref group=\"n\">Livre</ref><ref name=\"a\" />"
            + "<ref name=\"a\"></ref><ref name=\"a\"></ref><ref>Livre<!-- c --></ref>";

    // WHEN
    final List<CheckError> talkErrors = analyze("Discussion utilisateur:Paris", duplicates);
    final List<CheckError> singleErrors = analyze("Paris", "<ref>Livre</ref>");
    final List<CheckError> differentErrors = analyze("Paris", different);

    // THEN
    Assertions.assertThat(talkErrors).isEmpty();
    Assertions.assertThat(singleErrors).isEmpty();
    Assertions.assertThat(differentErrors).isEmpty();
  }

  @DisplayName("should handle a reference with an empty name as an unnamed reference")
  @Test
  void handleEmptyNameAsUnnamed() {
    // GIVEN
    final String text = "<ref name=\"\">Livre</ref><ref name=\"a\">Livre</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(new Replacement("<ref name=\"a\" />", true));
  }

  @DisplayName("should report duplicates separated by a list of references as false positives")
  @Test
  void ignoreDuplicatesSeparatedByReferencesList() {
    // GIVEN
    final String separatedByTag = "<ref>Livre</ref><references /><ref>Livre</ref>";
    final String separatedByTemplate = "<ref>Livre</ref>{{Références}}<ref>Livre</ref>";
    final String separatedForGroup =
        "<ref group=\"n\">Livre</ref>{{Références|groupe=\"n\"}}<ref group=\"n\">Livre</ref>"
            + "<ref group=\"m\">Livre</ref><references group=\"m\">\n</references>"
            + "<ref group=\"m\">Livre</ref>";
    final String otherGroup = "<ref>Livre</ref>{{Références|groupe=n}}<ref>Livre</ref>";
    final String insideReference = "<ref>A{{Références}}</ref><ref>A{{Références}}</ref>";

    // WHEN
    final List<CheckError> tagErrors = analyze("Paris", separatedByTag);
    final List<CheckError> templateErrors = analyze("Paris", separatedByTemplate);
    final List<CheckError> groupErrors = analyze("Paris", separatedForGroup);
    final List<CheckError> otherGroupErrors = analyze("Paris", otherGroup);
    final List<CheckError> insideReferenceErrors = analyze("Paris", insideReference);

    // THEN
    Assertions.assertThat(tagErrors)
        .extracting(CheckError::begin, CheckError::status, CheckError::replacements)
        .containsExactly(
            Assertions.tuple(
                separatedByTag.lastIndexOf("<ref>"), CheckErrorStatus.FALSE_POSITIVE, List.of()));
    Assertions.assertThat(tagErrors.getFirst().relatedAreas())
        .extracting(RelatedArea::begin, RelatedArea::label)
        .containsExactly(
            Assertions.tuple(0, GT._T("Same reference")),
            Assertions.tuple(separatedByTag.indexOf("<references"), GT._T("List of references")));
    Assertions.assertThat(templateErrors)
        .extracting(CheckError::status)
        .containsExactly(CheckErrorStatus.FALSE_POSITIVE);
    Assertions.assertThat(groupErrors)
        .extracting(CheckError::status)
        .containsExactly(CheckErrorStatus.FALSE_POSITIVE, CheckErrorStatus.FALSE_POSITIVE);
    Assertions.assertThat(otherGroupErrors).hasSize(2);
    Assertions.assertThat(insideReferenceErrors).hasSize(2);
  }

  @DisplayName("should split duplicates in runs between lists of references")
  @Test
  void splitDuplicatesBetweenReferencesLists() {
    // GIVEN
    final String text =
        "<ref name=\"a\">Livre</ref><ref>Livre</ref><references />"
            + "<ref>Livre</ref><ref name=\"b\">Livre</ref><references />"
            + "<ref>Livre</ref><ref>Livre</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(
            new Replacement("<ref name=\"a\" />", true),
            new Replacement("<ref name=\"b\" />", true));
    Assertions.assertThat(errors.getLast().begin()).isEqualTo(text.lastIndexOf("<ref>"));
  }

  @DisplayName("should compare references defined in the list of references with the text")
  @Test
  void compareReferencesInListWithText() {
    // GIVEN
    final String text =
        "<ref name=\"b\">Livre</ref>\n<references>\n<ref name=\"a\">Livre</ref>\n</references>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error -> {
              Assertions.assertThat(error.begin()).isZero();
              Assertions.assertThat(error.replacements())
                  .containsExactly(new Replacement("<ref name=\"a\" />", true));
            });
  }

  @DisplayName("should keep the reference defined in a references template")
  @Test
  void keepReferenceInReferencesTemplate() {
    // GIVEN
    final String text =
        "<ref name=\"b\">Livre</ref>{{Références|références=<ref name=\"a\">Livre</ref>}}";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(new Replacement("<ref name=\"a\" />", true));
  }

  @DisplayName("should keep a reference outside templates, with a real name, not numbered")
  @Test
  void keepBestNamedReference() {
    // GIVEN
    final String inTemplate = "{{Note|<ref name=\"a\">Livre</ref>}}<ref name=\"b\">Livre</ref>";
    final String generatedName =
        "<ref name=\":0\">Livre</ref><ref name=\":12\">Livre</ref><ref name=\"c\">Livre</ref>";
    final String colonName = "<ref name=\":c\">Livre</ref><ref name=\":0\">Livre</ref>";
    final String numberedName = "<ref name=\"Dupont2\">Livre</ref><ref name=\"Dupont\">Livre</ref>";
    final String partialName = "<ref name=\"Dupont2\">Livre</ref><ref name=\"Dupon\">Livre</ref>";
    final String refAutoName = "<ref name=\"ref_auto_1\">Livre</ref><ref name=\"d\">Livre</ref>";

    // WHEN
    final List<String> kept =
        List.of(inTemplate, generatedName, colonName, numberedName, partialName, refAutoName)
            .stream()
            .map(text -> keptReplacement(analyze("Paris", text)))
            .toList();

    // THEN
    Assertions.assertThat(kept)
        .containsExactly(
            "<ref name=\"b\" />",
            "<ref name=\"c\" />",
            "<ref name=\":c\" />",
            "<ref name=\"Dupont\" />",
            "<ref name=\"Dupont2\" />",
            "<ref name=\"d\" />");
  }

  @DisplayName(
      "should keep the first reference of the list of references, renamed with a real name")
  @Test
  void keepFirstReferenceInList() {
    // GIVEN
    final String text =
        "{{Note|<ref name=\"c\">Livre</ref>}}\n<references>\n<ref name=\":0\">Livre</ref>"
            + "<ref name=\"b\">Livre</ref>\n</references>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(
            new Replacement("<ref name=\"b\" />", true),
            new Replacement("<ref name=\"b\">Livre</ref>", true),
            new Replacement("<ref name=\"b\" />", false));
  }

  @DisplayName("should rename the kept reference with a real name of a removed reference")
  @Test
  void renameKeptReferenceWithRealName() {
    // GIVEN
    final String realName = "<ref name=\"bilan\">Livre</ref>";
    final String kept = "<ref name=\"ref_auto_1\">Livre</ref>";
    final String shortReference = "<ref name=\"ref_auto_1\" />";
    final String text =
        "{{Infobox|résultat=" + realName + "<ref name=\"bilan\"/>}}" + kept + shortReference;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);
    final List<CheckError> errorsWithoutShortReference =
        analyze("Paris", text.replace(shortReference, "<ref name=\"bilan\" />"));
    final String renamedText = text.replace(kept, "<ref name=\"bilan\">Livre</ref>");
    final List<CheckError> errorsAfterRenaming = analyze("Paris", renamedText);

    // THEN
    final RelatedArea keptArea =
        new RelatedArea(
            text.indexOf(kept), text.indexOf(kept) + kept.length(), GT._T("Kept reference"));
    final int keptBegin = text.indexOf(kept);
    Assertions.assertThat(errors)
        .containsExactly(
            shortReference(text, realName, "<ref name=\"bilan\" />", false, keptArea),
            new CheckError(
                ALGORITHM,
                keptBegin,
                keptBegin + kept.length(),
                CheckErrorStatus.ERROR,
                List.of(new Replacement("<ref name=\"bilan\">Livre</ref>", false)),
                List.of()),
            shortReference(text, shortReference, "<ref name=\"bilan\" />", true, keptArea));
    Assertions.assertThat(errorsWithoutShortReference)
        .flatExtracting(CheckError::replacements)
        .containsExactly(
            new Replacement("<ref name=\"bilan\" />", false),
            new Replacement("<ref name=\"bilan\">Livre</ref>", true));
    Assertions.assertThat(errorsAfterRenaming)
        .flatExtracting(CheckError::replacements)
        .containsExactly(new Replacement("<ref name=\"bilan\" />", true));
  }

  @DisplayName("should replace the short references using the name of a removed reference")
  @Test
  void replaceShortReferencesOfRemovedName() {
    // GIVEN
    final String kept = "<ref name=\"a\">Livre</ref>";
    final String removed = "<ref name=\"b\">Livre</ref>";
    final String shortReference = "<ref name=\"b\" />";
    final String text = kept + removed + "<ref name=\"c\" />" + shortReference;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    final RelatedArea keptArea = new RelatedArea(0, kept.length(), GT._T("Kept reference"));
    Assertions.assertThat(errors)
        .containsExactly(
            shortReference(text, removed, "<ref name=\"a\" />", false, keptArea),
            shortReference(text, shortReference, "<ref name=\"a\" />", true, keptArea));
  }

  @DisplayName("should keep the group of the references in the replacements")
  @Test
  void keepGroupInReplacements() {
    // GIVEN
    final String text = "<ref group=\"n\">Livre</ref><ref group=\"n\" name=\"a\">Livre</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(new Replacement("<ref group=\"n\" name=\"a\" />", true));
  }

  @DisplayName("should use the group of the list of references containing the reference")
  @Test
  void useGroupOfReferencesList() {
    // GIVEN
    final String inTag =
        "<ref group=\"n\">Livre</ref><references group=\"n\">\n<ref name=\"a\">Livre</ref>\n"
            + "</references>";
    final String inTemplate =
        "<ref group=\"n\">Livre</ref>{{Références|group=\" n \"|références="
            + "<ref name=\"a\">Livre</ref>}}";

    // WHEN
    final List<String> kept =
        List.of(inTag, inTemplate).stream()
            .map(text -> keptReplacement(analyze("Paris", text)))
            .toList();

    // THEN
    Assertions.assertThat(kept).containsOnly("<ref group=\"n\" name=\"a\" />");
  }

  @DisplayName("should report all unnamed duplicates and suggest a name for the first one")
  @Test
  void suggestNameForUnnamedDuplicates() {
    // GIVEN
    final String reference = "<ref>[http://example.org Le site] [http://example.com]</ref>";
    final String text = reference + reference + "<ref>Autre</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                reference.length(),
                List.of(
                    textInput(
                        "<ref",
                        ">[http://example.org Le site] [http://example.com]</ref>",
                        "Le site"),
                    new ExternalView(GT._T("External Viewer"), "http://example.org"),
                    new ExternalView(GT._T("External Viewer"), "http://example.com"))),
            new CheckError(ALGORITHM, reference.length(), 2 * reference.length(), List.of()));
  }

  @DisplayName("should name an unnamed reference from template parameters (legacy parameters)")
  @Test
  void nameFromTemplateParametersWithLegacyParameters() {
    // GIVEN
    givenConfiguration(
        Map.of(
            "error_081_template_params_frwiki",
            "Lien web|auteur|titre\n+Biblio|titre",
            "error_081_automatic_title_frwiki",
            "true"));
    givenGeneralConfiguration(REFERENCES_TEMPLATES, "Biblio|Ouvrage");
    final String web = "<ref group=\"n\">{{lien web|titre=<!-- x -->Site \"A\"}}</ref>";
    final String book = "<ref>{{Ouvrage|titre=Livre}}</ref>";
    final String text = web + web + book + book;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    final List<CheckError> firstErrors =
        errors.stream().filter(error -> !error.suggestions().isEmpty()).toList();
    Assertions.assertThat(errors).hasSize(4);
    Assertions.assertThat(firstErrors)
        .flatExtracting(error -> firstSuggestions(error, 1))
        .containsExactly(
            new Replacement(
                "<ref group=\"n\" name=\"Site A\">{{lien web|titre=<!-- x -->Site \"A\"}}</ref>",
                GT._T("Name the reference from template parameter"),
                true),
            new Replacement(
                "<ref name=\"Livre\">{{Ouvrage|titre=Livre}}</ref>",
                GT._T("Name the reference from template parameter"),
                true));
    Assertions.assertThat(firstErrors)
        .extracting(error -> ((TextInput) error.suggestions().get(1)).defaultValue())
        .containsExactly("Site A", "Livre");
  }

  @DisplayName("should not name an unnamed reference with a used or numeric name")
  @Test
  void ignoreUsedOrNumericNames() {
    // GIVEN
    givenConfiguration(
        Map.of(
            "error_081_template_params_frwiki",
            "Ouvrage|isbn|titre",
            "error_081_automatic_title_frwiki",
            "true"));
    final String text =
        "<ref name=\"Livre\">Autre</ref><ref>{{Ouvrage|isbn=123|titre=Livre}}</ref>"
            + "<ref>{{Ouvrage|isbn=123|titre=Livre}}</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors.getFirst().suggestions())
        .singleElement()
        .isInstanceOf(TextInput.class);
  }

  @DisplayName("should generate a name for an unnamed reference (YAML parameters)")
  @Test
  void generateNameWithYamlParameters() {
    // GIVEN
    givenYamlConfiguration(
        Map.of(
            "error_081_template_params_frwiki",
            "Ouvrage|titre",
            "error_081_automatic_title_frwiki",
            "false"),
        """
        automatic_title: true
        name_prefix: Ref
        """);
    final String text =
        "<ref name=\"Ref1\">Autre</ref><ref>{{Ouvrage|titre=Livre}}</ref>"
            + "<ref>{{Ouvrage|titre=Livre}}</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors.getFirst().suggestions().getFirst())
        .isEqualTo(
            new Replacement(
                "<ref name=\"Ref2\">{{Ouvrage|titre=Livre}}</ref>",
                GT._T("Generate a reference name"),
                true));
  }

  @DisplayName("should name from template parameters of templates and groups (YAML parameters)")
  @Test
  void nameFromTemplateParametersWithYamlParameters() {
    // GIVEN
    givenYamlConfiguration(
        Map.of("error_081_name_prefix_frwiki", "Ref"),
        """
        template_params:
          - template: Lien web
            parameters: [titre]
          - group: Biblio
            parameters: [auteur, titre]
        """);
    givenGeneralConfiguration(REFERENCES_TEMPLATES, "Biblio|Ouvrage");
    final String web = "<ref>{{Lien web|titre=Site}}</ref>";
    final String book = "<ref>{{Ouvrage|titre=Livre}}</ref>";
    final String other = "<ref>{{Article|titre=Revue}}</ref>";
    final String text = web + web + book + book + other + other;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> firstSuggestions(error, 1))
        .containsExactly(
            List.of(
                new Replacement(
                    "<ref name=\"Site\">{{Lien web|titre=Site}}</ref>",
                    GT._T("Name the reference from template parameter"),
                    false)),
            List.of(),
            List.of(
                new Replacement(
                    "<ref name=\"Livre\">{{Ouvrage|titre=Livre}}</ref>",
                    GT._T("Name the reference from template parameter"),
                    false)),
            List.of(),
            List.of(textInput("<ref", ">{{Article|titre=Revue}}</ref>", "")),
            List.of());
  }

  @DisplayName("should not generate names automatically without references templates")
  @Test
  void generateNameManuallyWithoutReferencesTemplates() {
    // GIVEN
    givenConfiguration(
        Map.of("error_081_name_prefix_frwiki", "Ref", "error_081_automatic_title_frwiki", "true"));
    givenReferencesTemplates("");

    // WHEN
    final List<CheckError> errors = analyze("Paris", "<ref>Livre</ref><ref>Livre</ref>");

    // THEN
    Assertions.assertThat(errors.getFirst().suggestions().getFirst())
        .isEqualTo(
            new Replacement(
                "<ref name=\"Ref1\">Livre</ref>", GT._T("Generate a reference name"), false));
  }

  @DisplayName("should not generate names with a prefix starting with a digit")
  @Test
  void ignorePrefixStartingWithDigit() {
    // GIVEN
    givenConfiguration(Map.of("error_081_name_prefix_frwiki", "1Ref"));

    // WHEN
    final List<CheckError> errors = analyze("Paris", "<ref>Livre</ref><ref>Livre</ref>");

    // THEN
    Assertions.assertThat(firstSuggestions(errors.getFirst(), 2))
        .containsExactly(textInput("<ref", ">Livre</ref>", ""));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static List<Suggestion> firstSuggestions(final CheckError error, final int count) {
    return error.suggestions().stream().limit(count).map(Suggestion.class::cast).toList();
  }

  private static String keptReplacement(final List<CheckError> errors) {
    return ((Replacement) errors.getFirst().suggestions().getFirst()).text();
  }

  private static CheckError shortReference(
      final String text,
      final String reference,
      final String replacement,
      final boolean automatic,
      final RelatedArea keptArea) {
    final int begin = text.indexOf(reference);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + reference.length(),
        CheckErrorStatus.ERROR,
        List.of(new Replacement(replacement, automatic)),
        List.of(keptArea));
  }

  private static Suggestion textInput(
      final String prefix, final String suffix, final String defaultValue) {
    return new TextInput(
        GT._T("Give a name to the <ref> tag"),
        GT._T("What name would you like to use for the <ref> tag ?"),
        prefix + " name=\"",
        "\"" + suffix,
        UNAUTHORIZED_CHARACTERS,
        defaultValue);
  }

  private void givenConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private void givenYamlConfiguration(final Map<String, String> properties, final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(properties, Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }

  private void givenReferencesTemplates(final String referencesTemplates) {
    givenGeneralConfiguration(referencesTemplates, "");
  }

  private void givenGeneralConfiguration(
      final String referencesTemplates, final String templateGroups) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(
            Map.of(
                "general_references_templates",
                referencesTemplates,
                "general_template_groups",
                templateGroups),
            Map.of()));
  }
}
