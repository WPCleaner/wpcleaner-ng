package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.analysis.PageAnalysisFactory;
import org.wpcleaner.api.api.query.Slot;
import org.wpcleaner.api.api.query.prop.revisions.ApiRevisions;
import org.wpcleaner.api.api.query.prop.revisions.MockApiRevisions;
import org.wpcleaner.api.api.query.prop.revisions.Page;
import org.wpcleaner.api.api.query.prop.revisions.Revision;
import org.wpcleaner.api.api.query.prop.revisions.RevisionSlot;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;
import org.wpcleaner.application.bot.BotSpringBootTest;
import org.wpcleaner.application.bot.request.RequestLimits;
import org.wpcleaner.lib.check.CheckAlgorithmRegistry;
import org.wpcleaner.lib.check.CheckErrorStatus;

@BotSpringBootTest
class CurrentRevisionCheckerTest {

  private static final WikiDefinition WIKI = WikipediaDefinitions.FR;
  private static final String ERRORS_FILE = "errors.jsonl";
  private static final String FALSE_POSITIVES_FILE = "false-positives.jsonl";
  private static final String WARNINGS_FILE = "warnings.jsonl";

  @Autowired private ApiRevisions apiRevisions;
  @Autowired private CheckAlgorithmRegistry algorithmRegistry;
  @Autowired private MockApiRevisions mockApiRevisions;
  @Autowired private MockRestServiceServer mediaWikiServer;
  @Autowired private PageAnalysisFactory analysisFactory;

  @TempDir private Path folder;

  @BeforeEach
  void setUp() {
    mediaWikiServer.reset();
  }

  @DisplayName("should count the pages waiting for a check until their batch is checked")
  @Test
  void countPendingPages() throws IOException, InterruptedException {
    // GIVEN
    mockApiRevisions
        .givenRetrieveRevisionsByPageId(
            WIKI, List.of(1, 2, 3), CurrentPagesRetriever.CURRENT_REVISION_QUERY)
        .willReturn(List.of(new Page(true, 0, 1, List.of(), "Paris")));

    // WHEN
    final CurrentRevisionChecker checker =
        check(
            50, List.of(createCandidate(1, 100), createCandidate(2, 200), createCandidate(3, 300)));

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(checker.getPendingPages()).isZero();
    Assertions.assertThat(checker.getCheckedPages()).isEqualTo(3);
    Assertions.assertThat(checker.getPagesWithErrors()).isZero();
  }

  @DisplayName(
      "should report the errors of the content files when the current revision is the same")
  @Test
  void reportUnchangedPages() throws IOException, InterruptedException {
    // GIVEN
    mockApiRevisions
        .givenRetrieveRevisionsByPageId(
            WIKI, List.of(1), CurrentPagesRetriever.CURRENT_REVISION_QUERY)
        .willReturn(List.of(createPage(1, 100, null)));

    // WHEN
    final CurrentRevisionChecker checker = check(50, List.of(createCandidate(1, 100)));

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(checker.getUnchangedPages()).isEqualTo(1);
    Assertions.assertThat(checker.getPagesWithErrors()).isEqualTo(1);
    Assertions.assertThat(folder.resolve(ERRORS_FILE))
        .content(StandardCharsets.UTF_8)
        .contains("\"pageId\":1,\"namespace\":0,\"title\":\"Page 1\"")
        .contains("[[Page 1]]");
  }

  @DisplayName("should write the false positives in a separate file")
  @Test
  void writeFalsePositives() throws IOException, InterruptedException {
    // GIVEN
    mockApiRevisions
        .givenRetrieveRevisionsByPageId(
            WIKI, List.of(1, 2), CurrentPagesRetriever.CURRENT_REVISION_QUERY)
        .willReturn(List.of(createPage(1, 100, null), createPage(2, 200, null)));

    // WHEN
    final CurrentRevisionChecker checker =
        check(
            50,
            List.of(
                createCandidate(
                    1,
                    100,
                    List.of(
                        new ReportedError(48, "[[Real]]", List.of(), CheckErrorStatus.ERROR),
                        new ReportedError(
                            48, "[[False]]", List.of(), CheckErrorStatus.FALSE_POSITIVE))),
                createCandidate(
                    2,
                    200,
                    List.of(
                        new ReportedError(
                            48, "[[Only false]]", List.of(), CheckErrorStatus.FALSE_POSITIVE)))));

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(checker.getPagesWithErrors()).isEqualTo(1);
    Assertions.assertThat(folder.resolve(ERRORS_FILE))
        .content(StandardCharsets.UTF_8)
        .contains("\"pageId\":1", "[[Real]]")
        .doesNotContain("\"pageId\":2", "False", "status");
    Assertions.assertThat(folder.resolve(FALSE_POSITIVES_FILE))
        .content(StandardCharsets.UTF_8)
        .contains("\"pageId\":1", "\"pageId\":2", "[[False]]", "[[Only false]]")
        .doesNotContain("[[Real]]");
  }

  @DisplayName("should write the warnings in a separate file")
  @Test
  void writeWarnings() throws IOException, InterruptedException {
    // GIVEN
    mockApiRevisions
        .givenRetrieveRevisionsByPageId(
            WIKI, List.of(1, 2), CurrentPagesRetriever.CURRENT_REVISION_QUERY)
        .willReturn(List.of(createPage(1, 100, null), createPage(2, 200, null)));

    // WHEN
    final CurrentRevisionChecker checker =
        check(
            50,
            List.of(
                createCandidate(
                    1,
                    100,
                    List.of(
                        new ReportedError(
                            525, "<span>Real</span>", List.of(), CheckErrorStatus.ERROR),
                        new ReportedError(
                            525,
                            "<span id=\"w\">Warning</span>",
                            List.of(),
                            CheckErrorStatus.WARNING))),
                createCandidate(
                    2,
                    200,
                    List.of(
                        new ReportedError(
                            525,
                            "<span class=\"o\">Only warning</span>",
                            List.of(),
                            CheckErrorStatus.WARNING)))));

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(checker.getPagesWithErrors()).isEqualTo(1);
    Assertions.assertThat(folder.resolve(ERRORS_FILE))
        .content(StandardCharsets.UTF_8)
        .contains("\"pageId\":1", "Real")
        .doesNotContain("\"pageId\":2", "Warning", "warning");
    Assertions.assertThat(folder.resolve(WARNINGS_FILE))
        .content(StandardCharsets.UTF_8)
        .contains("\"pageId\":1", "\"pageId\":2", "Warning", "Only warning")
        .doesNotContain("Real");
    Assertions.assertThat(folder.resolve(FALSE_POSITIVES_FILE)).isEmptyFile();
  }

  @DisplayName("should analyze the current content in full batches when the revision has changed")
  @Test
  void analyzeChangedPages() throws IOException, InterruptedException {
    // GIVEN
    mockApiRevisions
        .givenRetrieveRevisionsByPageId(
            WIKI, List.of(1, 2), CurrentPagesRetriever.CURRENT_REVISION_QUERY)
        .willReturn(List.of(createPage(1, 101, null), createPage(2, 200, null)));
    mockApiRevisions
        .givenRetrieveRevisionsByPageId(
            WIKI, List.of(3, 4), CurrentPagesRetriever.CURRENT_REVISION_QUERY)
        .willReturn(List.of(createPage(3, 301, null), createPage(4, 400, null)));
    mockApiRevisions
        .givenRetrieveRevisionsByPageId(
            WIKI, List.of(1, 3), CurrentPagesRetriever.CURRENT_CONTENT_QUERY)
        .willReturn(List.of(createPage(1, 101, "Text"), createPage(3, 301, "Text")));

    // WHEN
    final CurrentRevisionChecker checker =
        check(
            2,
            List.of(
                createCandidate(1, 100),
                createCandidate(2, 200),
                createCandidate(3, 300),
                createCandidate(4, 400)));

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(checker.getCheckedPages()).isEqualTo(4);
    Assertions.assertThat(checker.getUnchangedPages()).isEqualTo(2);
    Assertions.assertThat(checker.getPagesWithErrors()).isEqualTo(2);
    Assertions.assertThat(folder.resolve(ERRORS_FILE))
        .content(StandardCharsets.UTF_8)
        .contains("\"pageId\":2", "\"pageId\":4")
        .doesNotContain("\"pageId\":1", "\"pageId\":3");
  }

  @DisplayName("should fail when the errors cannot be written")
  @Test
  void failWhenWritingFails() throws IOException {
    // GIVEN
    mockApiRevisions
        .givenRetrieveRevisionsByPageId(
            WIKI, List.of(1), CurrentPagesRetriever.CURRENT_REVISION_QUERY)
        .willReturn(List.of(createPage(1, 100, null)));
    final PageErrorsWriter closedWriter = new PageErrorsWriter(folder.resolve(ERRORS_FILE));
    closedWriter.close();
    final CurrentRevisionChecker checker =
        createChecker(50, new PageErrorsWriters(closedWriter, closedWriter, closedWriter));
    checker.add(createCandidate(1, 100));
    checker.finish();

    // WHEN / THEN
    Assertions.assertThatThrownBy(checker::call).isInstanceOf(IOException.class);
  }

  private CurrentRevisionChecker check(final int maxPageIds, final List<CandidatePage> candidates)
      throws IOException, InterruptedException {
    try (PageErrorsWriter writer = new PageErrorsWriter(folder.resolve(ERRORS_FILE));
        PageErrorsWriter falsePositivesWriter =
            new PageErrorsWriter(folder.resolve(FALSE_POSITIVES_FILE));
        PageErrorsWriter warningsWriter = new PageErrorsWriter(folder.resolve(WARNINGS_FILE))) {
      final CurrentRevisionChecker checker =
          createChecker(
              maxPageIds, new PageErrorsWriters(writer, falsePositivesWriter, warningsWriter));
      candidates.forEach(checker::add);
      checker.finish();
      checker.call();
      return checker;
    }
  }

  private CurrentRevisionChecker createChecker(
      final int maxPageIds, final PageErrorsWriters writers) {
    return new CurrentRevisionChecker(
        new CurrentPagesRetriever(WIKI, apiRevisions, new RequestLimits(maxPageIds, 60_000)),
        new PageErrorsDetector(WIKI, analysisFactory, algorithmRegistry, List.of()),
        writers,
        maxPageIds);
  }

  private static CandidatePage createCandidate(final int pageId, final int revisionId) {
    return createCandidate(
        pageId,
        revisionId,
        List.of(
            new ReportedError(
                48, "[[Page %d]]".formatted(pageId), List.of(), CheckErrorStatus.ERROR)));
  }

  private static CandidatePage createCandidate(
      final int pageId, final int revisionId, final List<ReportedError> errors) {
    return new CandidatePage(revisionId, new PageErrors(pageId, 0, "Page " + pageId, errors));
  }

  private static Page createPage(
      final int pageId, final int revisionId, @Nullable final String content) {
    final Revision revision =
        new Revision(
            null,
            false,
            null,
            null,
            revisionId,
            null,
            null,
            content == null
                ? Map.of()
                : Map.of(Slot.MAIN.value, new RevisionSlot(content, "wikitext", null, null)),
            List.of(),
            null,
            null,
            null);
    return new Page(false, 0, pageId, List.of(revision), "Page " + pageId);
  }
}
