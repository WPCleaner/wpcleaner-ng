package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.api.ApiError;
import org.wpcleaner.api.api.CurrentUserService;
import org.wpcleaner.api.api.edit.Edit;
import org.wpcleaner.api.api.edit.EditQueryByTitle;
import org.wpcleaner.api.api.edit.EditQueryCommon;
import org.wpcleaner.api.api.edit.MockApiEdit;
import org.wpcleaner.api.api.query.meta.siteinfo.Namespace;
import org.wpcleaner.api.api.query.meta.tokens.MockApiTokens;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.application.base.ApplicationLogin;
import org.wpcleaner.application.bot.BotCredentialsReader;
import org.wpcleaner.application.bot.BotRunner;
import org.wpcleaner.application.bot.BotSpringBootTest;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationLoader;
import org.wpcleaner.lib.check.server.CheckWikiServer;
import org.wpcleaner.lib.check.server.MockCheckWikiServer;

@BotSpringBootTest
class FixTaskTest {

  private static final int ALGORITHM = 48;
  private static final int CATEGORY_WITH_SPACE = 22;
  private static final int LINK_EQUAL_TO_TEXT = 64;
  private static final Set<Integer> ALGORITHMS =
      Set.of(ALGORITHM, CATEGORY_WITH_SPACE, LINK_EQUAL_TO_TEXT);
  private static final String ALGORITHM_NAME = "Lien vers l’article";
  private static final String COMMENT = "Correction syntaxique";
  private static final String LINT_CATEGORY = "missing-end-tag";
  private static final String CSRF_TOKEN = "csrf-token+\\";
  private static final int NEW_REVISION = 1001;
  private static final String TITLE_WITH_SLASH = "Œuvres d'AC/DC";
  private static final int LONG_TITLE_ACCENTS = 120;
  private static final List<Namespace> NAMESPACES =
      Stream.concat(
              Stream.of(
                  new Namespace(
                      null, "first-letter", true, CommonNamespaces.MAIN.id, "", "", false)),
              BotCredentialsReader.NAMESPACES.stream())
          .toList();

  @Autowired private ApplicationLogin applicationLogin;
  @Autowired private BotRunner botRunner;
  @Autowired private CheckWikiConfigurationLoader checkWikiConfigurationLoader;
  @Autowired private CurrentUserService currentUserService;
  @Autowired private MockApiEdit mockApiEdit;
  @Autowired private MockApiTokens mockApiTokens;
  @Autowired private MockWikiContents mockWikiContents;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @Value("${version.prefix}")
  private String versionPrefix;

  @TempDir private Path folder;

  @BeforeEach
  void setUp() {
    currentUserService.logout();
    mediaWikiServer.reset();
  }

  @DisplayName("should save the pages linked from wiki pages, and mark the errors as fixed")
  @Test
  void fixLinkedPages() throws IOException {
    // GIVEN
    final Path script =
        givenScript(
            """
            tasks:
              - type: fix
                comment: %s
                sources:
                  - type: wikiPages
                    pages: [Liste]
                changes:
                  algorithms: [48]
            """
                .formatted(COMMENT));
    givenLogin();
    mockWikiContents.givenContents(
        List.of("Liste"), List.of(MockWikiContents.createPage(0, "Liste", "[[Paris]], [[Lyon]]")));
    mockWikiContents.givenContents(
        List.of("Paris", "Lyon"),
        List.of(
            MockWikiContents.createPage(0, "Paris", "'''[[Paris]]''' est une ville."),
            MockWikiContents.createPage(0, "Lyon", "Lyon est une ville.")));
    mockApiTokens.givenCsrfToken(BotCredentialsReader.WIKI, CSRF_TOKEN);
    mockApiEdit
        .givenEdit(BotCredentialsReader.WIKI, createEdit("Paris", "'''Paris''' est une ville."))
        .willReturn(
            new Edit(
                Edit.RESULT_SUCCESS,
                1,
                "Paris",
                null,
                NEW_REVISION,
                MockWikiContents.TIMESTAMP.plusSeconds(1)));
    new MockCheckWikiServer(mediaWikiServer)
        .givenMarkAsFixed(BotCredentialsReader.WIKI, ALGORITHM, "Paris");
    final Path output = folder.resolve("output");

    // WHEN
    final int exitCode = runBot(script, output);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.SUCCESS);
    Assertions.assertThat(reportFile(output))
        .content(StandardCharsets.UTF_8)
        .isEqualTo("* [[Paris]] (%d): %s\n".formatted(NEW_REVISION, ALGORITHM_NAME));
  }

  @DisplayName("should split the retrieval of the contents when the titles are too long for a URL")
  @Test
  void splitLongTitles() throws IOException {
    // GIVEN
    final Path script =
        givenScript(
            """
            tasks:
              - type: fix
                comment: %s
                sources:
                  - type: wikiPages
                    pages: [Liste]
                changes:
                  algorithms: [48]
            """
                .formatted(COMMENT));
    givenLogin();
    final String longText = "é".repeat(LONG_TITLE_ACCENTS);
    final List<String> titles =
        IntStream.rangeClosed(1, 6).mapToObj(index -> "Ville " + longText + index).toList();
    Assertions.assertThat(
            titles.stream()
                .mapToInt(title -> URLEncoder.encode(title, StandardCharsets.UTF_8).length())
                .sum())
        .isGreaterThan(WikiReader.MAX_ENCODED_TITLES_LENGTH);
    mockWikiContents.givenContents(
        List.of("Liste"),
        List.of(
            MockWikiContents.createPage(
                0,
                "Liste",
                titles.stream().map(title -> "[[" + title + "]]").collect(Collectors.joining()))));
    mockWikiContents.givenContents(
        titles.subList(0, 5), MockWikiContents.createPages(titles.subList(0, 5)));
    mockWikiContents.givenContents(
        titles.subList(5, 6), MockWikiContents.createPages(titles.subList(5, 6)));
    final Path output = folder.resolve("output");

    // WHEN
    final int exitCode = runBot(script, output);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.SUCCESS);
    Assertions.assertThat(reportFile(output)).content(StandardCharsets.UTF_8).isEmpty();
  }

  @DisplayName(
      "should simulate the fixes of the pages linked from local files, except for nobots, in a new output")
  @Test
  void simulateFixesOfLocalFiles() throws IOException {
    // GIVEN
    Files.writeString(
        folder.resolve("list-1.txt"),
        "* [[Œuvres d'AC/DC]]\n* [[Marseille]]",
        StandardCharsets.UTF_8);
    Files.writeString(folder.resolve("other.txt"), "* [[Lyon]]", StandardCharsets.UTF_8);
    final Path script =
        givenScript(
            """
            tasks:
              - type: fix
                comment: %s
                simulate: true
                sources:
                  - type: localFiles
                    files: ['%s']
                changes:
                  algorithms: [48]
              - type: fix
                comment: %s
                simulate: true
                sources:
                  - type: localFiles
                    files: ['%s']
                changes:
                  algorithms: [48]
            """
                .formatted(
                    COMMENT,
                    folder + File.separator + "list-*.txt",
                    COMMENT,
                    folder.resolve("other.txt")));
    givenLogin();
    mockWikiContents.givenContents(
        List.of(TITLE_WITH_SLASH, "Marseille"),
        List.of(
            MockWikiContents.createPage(
                0, TITLE_WITH_SLASH, "'''[[%s]]''' de 1980.".formatted(TITLE_WITH_SLASH)),
            MockWikiContents.createPage(
                0, "Marseille", "{{nobots}}'''[[Marseille]]''' est une ville.")));
    mockWikiContents.givenContents(
        List.of("Lyon"),
        List.of(MockWikiContents.createPage(0, "Lyon", "'''[[Lyon]]''' est une ville.")));
    final Path output = folder.resolve("output");
    Files.createDirectories(output);
    Files.writeString(reportFile(output), "* [[Report of a previous run]]", StandardCharsets.UTF_8);
    final Path simulationFolder =
        output.resolve(BotCredentialsReader.WIKI.code() + FixExecutor.SIMULATION_FOLDER_SUFFIX);
    Files.createDirectories(simulationFolder);
    Files.writeString(
        simulationFolder.resolve("Simulation of a previous run.txt"), "", StandardCharsets.UTF_8);

    // WHEN
    final int exitCode = runBot(script, output);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.SUCCESS);
    Assertions.assertThat(reportFile(output))
        .content(StandardCharsets.UTF_8)
        .isEqualTo(
            "* [[%s]] (%s): %s\n* [[Lyon]] (%s): %s\n"
                .formatted(
                    TITLE_WITH_SLASH,
                    PageProcessor.SIMULATED,
                    ALGORITHM_NAME,
                    PageProcessor.SIMULATED,
                    ALGORITHM_NAME));
    Assertions.assertThat(simulationFolder)
        .isDirectoryContaining(path -> "Lyon.txt".equals(path.getFileName().toString()))
        .isDirectoryNotContaining(
            path -> "Simulation of a previous run.txt".equals(path.getFileName().toString()));
    Assertions.assertThat(
            output
                .resolve(BotCredentialsReader.WIKI.code() + FixExecutor.SIMULATION_FOLDER_SUFFIX)
                .resolve("Œuvres d'AC%2FDC.txt"))
        .content(StandardCharsets.UTF_8)
        .isEqualTo("'''Œuvres d'AC/DC''' de 1980.");
  }

  @DisplayName("should fix the pages listed on Check Wiki and the members of categories")
  @Test
  void simulateFixesOfCheckWikiAndCategories() throws IOException {
    // GIVEN
    final Path script =
        givenScript(
            """
            tasks:
              - type: fix
                comment: %s
                simulate: true
                namespaces: [0]
                sources:
                  - type: checkWiki
                    algorithms: [48]
                  - type: categoryMembers
                    categories: [Catégorie:Ville]
                    depth: 1
                changes:
                  algorithms: [48]
            """
                .formatted(COMMENT));
    givenLogin();
    new MockCheckWikiServer(mediaWikiServer)
        .givenPages(
            BotCredentialsReader.WIKI,
            ALGORITHM,
            CheckWikiServer.MAX_LISTED_PAGES,
            List.of("Nice"));
    mockWikiContents.givenContents(
        List.of("Nice"),
        List.of(MockWikiContents.createPage(0, "Nice", "'''[[Nice]]''' est une ville.")));
    mockWikiContents.givenMembers(
        "Catégorie:Ville",
        true,
        List.of(
            MockWikiContents.createMember(CommonNamespaces.MAIN.id, "Paris"),
            MockWikiContents.createMember(
                CommonNamespaces.CATEGORY.id, "Catégorie:Ville de France"),
            MockWikiContents.createMember(CommonNamespaces.USER.id, "Utilisateur:Bot")));
    mockWikiContents.givenMembers(
        "Catégorie:Ville de France",
        false,
        List.of(MockWikiContents.createMember(CommonNamespaces.MAIN.id, "Lyon")));
    mockWikiContents.givenContents(
        List.of("Paris", "Lyon"),
        List.of(
            MockWikiContents.createPage(0, "Paris", "Paris est une ville."),
            MockWikiContents.createPage(0, "Lyon", "'''[[Lyon]]''' est une ville.")));
    final Path output = folder.resolve("output");

    // WHEN
    final int exitCode = runBot(script, output);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.SUCCESS);
    Assertions.assertThat(reportFile(output))
        .content(StandardCharsets.UTF_8)
        .isEqualTo(
            """
            * [[Nice]] (%1$s): %2$s
            * [[Lyon]] (%1$s): %2$s
            """
                .formatted(PageProcessor.SIMULATED, ALGORITHM_NAME));
  }

  @DisplayName("should fix once each page with lint errors of the category")
  @Test
  void simulateFixesOfLintErrors() throws IOException {
    // GIVEN
    final Path script =
        givenScript(
            """
            tasks:
              - type: fix
                comment: %s
                simulate: true
                namespaces: [0]
                sources:
                  - type: lint
                    category: %s
                changes:
                  algorithms: [48]
            """
                .formatted(COMMENT, LINT_CATEGORY));
    givenLogin();
    mockWikiContents.givenLintErrors(
        LINT_CATEGORY,
        List.of(
            MockWikiContents.createLintError(LINT_CATEGORY, 1, CommonNamespaces.MAIN.id, "Paris"),
            MockWikiContents.createLintError(
                LINT_CATEGORY, 2, CommonNamespaces.USER.id, "Utilisateur:Bot"),
            MockWikiContents.createLintError(LINT_CATEGORY, 3, CommonNamespaces.MAIN.id, "Paris"),
            MockWikiContents.createLintError(LINT_CATEGORY, 4, CommonNamespaces.MAIN.id, "Lyon")));
    mockWikiContents.givenContents(
        List.of("Paris", "Lyon"),
        List.of(
            MockWikiContents.createPage(0, "Paris", "Paris est une ville."),
            MockWikiContents.createPage(0, "Lyon", "'''[[Lyon]]''' est une ville.")));
    final Path output = folder.resolve("output");

    // WHEN
    final int exitCode = runBot(script, output);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.SUCCESS);
    Assertions.assertThat(reportFile(output))
        .content(StandardCharsets.UTF_8)
        .isEqualTo("* [[Lyon]] (%s): %s\n".formatted(PageProcessor.SIMULATED, ALGORITHM_NAME));
  }

  @DisplayName("should fix once each page reported by the abuse filter")
  @Test
  void simulateFixesOfAbuseFilter() throws IOException {
    // GIVEN
    final Path script =
        givenScript(
            """
            tasks:
              - type: fix
                comment: %s
                simulate: true
                namespaces: [0]
                sources:
                  - type: abuseFilter
                    abuseFilter: 241
                changes:
                  algorithms: [48]
            """
                .formatted(COMMENT));
    givenLogin();
    mockWikiContents.givenAbuseLog(
        241,
        List.of(
            MockWikiContents.createAbuseLogEntry(CommonNamespaces.MAIN.id, "Paris"),
            MockWikiContents.createAbuseLogEntry(CommonNamespaces.USER.id, "Utilisateur:Bot"),
            MockWikiContents.createAbuseLogEntry(CommonNamespaces.MAIN.id, "Paris"),
            MockWikiContents.createAbuseLogEntry(CommonNamespaces.MAIN.id, "Lyon")));
    mockWikiContents.givenContents(
        List.of("Paris", "Lyon"),
        List.of(
            MockWikiContents.createPage(0, "Paris", "Paris est une ville."),
            MockWikiContents.createPage(0, "Lyon", "'''[[Lyon]]''' est une ville.")));
    final Path output = folder.resolve("output");

    // WHEN
    final int exitCode = runBot(script, output);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.SUCCESS);
    Assertions.assertThat(reportFile(output))
        .content(StandardCharsets.UTF_8)
        .isEqualTo("* [[Lyon]] (%s): %s\n".formatted(PageProcessor.SIMULATED, ALGORITHM_NAME));
  }

  @DisplayName("should follow the lint errors continuation up to the maximum number of errors")
  @Test
  void simulateFixesOfLintErrorsUpToMaximum() throws IOException {
    // GIVEN
    final Path script =
        givenScript(
            """
            tasks:
              - type: fix
                comment: %s
                simulate: true
                sources:
                  - type: lint
                    category: %s
                    maxErrors: 3
                changes:
                  algorithms: [48]
            """
                .formatted(COMMENT, LINT_CATEGORY));
    givenLogin();
    final Map<String, String> firstContinuation = Map.of("lntfrom", "3", "continue", "-||");
    mockWikiContents.givenLintErrors(
        LINT_CATEGORY,
        Map.of(),
        List.of(
            MockWikiContents.createLintError(LINT_CATEGORY, 1, CommonNamespaces.MAIN.id, "Paris"),
            MockWikiContents.createLintError(LINT_CATEGORY, 2, CommonNamespaces.MAIN.id, "Lyon")),
        firstContinuation);
    mockWikiContents.givenLintErrors(
        LINT_CATEGORY,
        firstContinuation,
        List.of(
            MockWikiContents.createLintError(LINT_CATEGORY, 3, CommonNamespaces.MAIN.id, "Paris"),
            MockWikiContents.createLintError(
                LINT_CATEGORY, 4, CommonNamespaces.MAIN.id, "Marseille")),
        Map.of("lntfrom", "5", "continue", "-||"));
    mockWikiContents.givenContents(
        List.of("Paris", "Lyon"),
        List.of(
            MockWikiContents.createPage(0, "Paris", "Paris est une ville."),
            MockWikiContents.createPage(0, "Lyon", "'''[[Lyon]]''' est une ville.")));
    final Path output = folder.resolve("output");

    // WHEN
    final int exitCode = runBot(script, output);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.SUCCESS);
    Assertions.assertThat(reportFile(output))
        .content(StandardCharsets.UTF_8)
        .isEqualTo("* [[Lyon]] (%s): %s\n".formatted(PageProcessor.SIMULATED, ALGORITHM_NAME));
  }

  @DisplayName(
      "should apply the additional algorithms of the additional algorithms task and of the fix task")
  @Test
  void simulateFixesWithAdditionalAlgorithms() throws IOException {
    // GIVEN
    final Path script =
        givenScript(
            """
            tasks:
              - type: additionalAlgorithms
                algorithms: [%d]
              - type: fix
                comment: %s
                simulate: true
                sources:
                  - type: wikiPages
                    pages: [Liste]
                changes:
                  algorithms: [%d]
                  additionalAlgorithms: [%d]
                  formatting: false
            """
                .formatted(LINK_EQUAL_TO_TEXT, COMMENT, ALGORITHM, CATEGORY_WITH_SPACE));
    givenLogin();
    mockWikiContents.givenContents(
        List.of("Liste"), List.of(MockWikiContents.createPage(0, "Liste", "[[Paris]]")));
    mockWikiContents.givenContents(
        List.of("Paris"),
        List.of(
            MockWikiContents.createPage(
                0, "Paris", "'''[[Paris]]''' est une [[ville|ville]].\n\n[[Catégorie: Ville]]")));
    final Path output = folder.resolve("output");

    // WHEN
    final int exitCode = runBot(script, output);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.SUCCESS);
    Assertions.assertThat(
            output
                .resolve(BotCredentialsReader.WIKI.code() + FixExecutor.SIMULATION_FOLDER_SUFFIX)
                .resolve("Paris.txt"))
        .content(StandardCharsets.UTF_8)
        .isEqualTo("'''Paris''' est une [[ville]].\n\n[[Catégorie:Ville]]");
  }

  @DisplayName("should stop when the account is blocked")
  @Test
  void stopWhenBlocked() throws IOException {
    // GIVEN
    final Path script =
        givenScript(
            """
            tasks:
              - type: fix
                comment: %s
                sources:
                  - type: wikiPages
                    pages: [Liste]
                changes:
                  algorithms: [48]
            """
                .formatted(COMMENT));
    givenLogin();
    mockWikiContents.givenContents(
        List.of("Liste"), List.of(MockWikiContents.createPage(0, "Liste", "[[Paris]]")));
    mockWikiContents.givenContents(
        List.of("Paris"),
        List.of(MockWikiContents.createPage(0, "Paris", "'''[[Paris]]''' est une ville.")));
    mockApiTokens.givenCsrfToken(BotCredentialsReader.WIKI, CSRF_TOKEN);
    mockApiEdit
        .givenEdit(BotCredentialsReader.WIKI, createEdit("Paris", "'''Paris''' est une ville."))
        .willReturnErrors(List.of(new ApiError("blocked", "main", "You have been blocked.")));

    // WHEN
    final int exitCode = runBot(script, folder.resolve("output"));

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(exitCode).isEqualTo(BotRunner.FAILURE);
  }

  private int runBot(final Path script, final Path output) {
    return botRunner.run(
        "--wiki=" + BotCredentialsReader.WIKI.code(),
        "--script=" + script,
        "--content-folder=" + folder.resolve("content"),
        "--output-folder=" + output);
  }

  private void givenLogin() {
    checkWikiConfigurationLoader.addAlgorithms(ALGORITHMS);
    try {
      applicationLogin.givenLogin(
          BotCredentialsReader.WIKI,
          BotCredentialsReader.USERNAME,
          new ApplicationLogin.LoginData(NAMESPACES, List.of(), List.of("bot"), List.of())
              .withCheckWikiConfiguration(
                  """
                  error_048_prio_frwiki=3 END
                  error_048_head_frwiki=%s END
                  error_022_prio_frwiki=3 END
                  error_064_prio_frwiki=3 END
                  """
                      .formatted(ALGORITHM_NAME)));
    } finally {
      checkWikiConfigurationLoader.removeAlgorithms(ALGORITHMS);
    }
  }

  private EditQueryByTitle createEdit(final String title, final String text) {
    return new EditQueryByTitle(
        title,
        EditQueryCommon.emptyBuilder()
            .text(text)
            .summary("WPCleanerNG v%s - %s (%s)".formatted(versionPrefix, COMMENT, ALGORITHM_NAME))
            .baseTimestamp(MockWikiContents.TIMESTAMP)
            .noCreate(true)
            .bot(true)
            .token(CSRF_TOKEN)
            .build());
  }

  private Path givenScript(final String content) throws IOException {
    final Path script = folder.resolve("script.yaml");
    Files.writeString(script, content, StandardCharsets.UTF_8);
    return script;
  }

  private static Path reportFile(final Path output) {
    return output.resolve(BotCredentialsReader.WIKI.code() + FixExecutor.REPORT_FILE_SUFFIX);
  }
}
