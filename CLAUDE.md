# WPCleaner-NG

Modular Spring Boot application running maintenance tasks on MediaWiki wikis (like Wikipedia).
Full rewrite of the original [WPCleaner](https://github.com/WPCleaner/wpcleaner).

## Tech stack

- Java 25 (see `.sdkmanrc`), Spring Boot 4.x, JavaFX GUI
- Gradle with Kotlin DSL; conventions and quality plugins live in `build-logic/`
- JUnit 5, AssertJ, Mockito
- Internationalization with gettext (`wpcleaner-translations`)

## Modules

Modules are discovered automatically by `settings.gradle.kts` and are **always addressed by their
folder name only**, even when nested:

- `:wpcleaner-api` – MediaWiki API client (`org.wpcleaner.api.api.*`)
- `:wpcleaner-application-base`, `:wpcleaner-application-gui` (under `wpcleaner-application/`)
- `:wpcleaner-lib-check` (under `wpcleaner-lib/`) – Check Wiki algorithms on a `PageAnalysis` (`org.wpcleaner.lib.check.*`)
- `:wpcleaner-lib-image` (under `wpcleaner-lib/`)
- `:wpcleaner-dependencies` – enforced platform (dependency versions)
- `:wpcleaner-launcher` – standalone launcher installing, updating and starting the application (no Spring, packaged with `jpackage`)
- `:wpcleaner-translations`

Use `:wpcleaner-lib-image:test`, not `:wpcleaner-lib:wpcleaner-lib-image:test`.
If Gradle reports "ambiguous matches", the error lists the valid module names.

## Commands

- Single test: `./gradlew :<module>:test --tests <full.package.TestClass>`
- JavaFX tests run headless (no window on screen); add `-Pwpcleaner.test.headless=false` to display windows
- Tests calling a real MediaWiki server (`src/apiTest` source set, not run by `test` nor `build`):
  `./gradlew :wpcleaner-api:apiTest --tests <full.package.TestClass>`
  (also in `:wpcleaner-lib-check`, comparing detected errors with the Check Wiki lists)
- ISBN ranges (`isbn-ranges.txt` in `wpcleaner-lib-check`), downloaded from the International ISBN Agency:
  `./gradlew :wpcleaner-lib-check:updateIsbnRanges`
- Format: `./gradlew :<module>:spotlessApply` (run before declaring work done)
- Static analysis (mandatory, must pass): `./gradlew :<module>:pmdMain :<module>:pmdTest`
- Full build: `./gradlew build`
- Translations, when a change adds or changes `GT._T(...)` strings: `./gradlew -q generatePotFile updatePoFiles`,
  then translate the empty and `fuzzy` entries of `wpcleaner-translations/src/main/resources/fr.po` into French;
  commit `WPCleaner.pot` and `fr.po` with the change (`fr.mo` is generated, not tracked)

## Coding standards

- **No `var`**: always declare explicit types.
- **`final` everywhere**: local variables and parameters.
- **Records over classes** for data carriers; immutable collections (`List.of`, `Map.of`).
- **No code comments**: express intent through names of variables, methods and types.
  The SPDX license header at the top of each file is the only exception — copy it from a sibling file.
- **Private by default**: a method used only in its own class must be `private`.
- **Composition over inheritance.**
- **Imports over fully qualified names**, even if a PMD warning must be suppressed.
- **PMD warnings**: fix the code rather than suppress the warning:
  - Split a class near the coupling or import limit (a dedicated form, action or test class);
    group related parameters in a record; catch the specific exception where it is thrown.
  - When a rule doesn't fit a whole kind of code (records, enums…), change the rule in both
    `config/pmd/pmd.xml` and `pmd-test.xml` (`violationSuppressXPath`) instead of suppressing it in each class.
  - Suppress on the narrowest element (the nested builder, not the enclosing record), with a
    why-comment just above `@SuppressWarnings`.
- **Reuse existing vocabulary**: don't introduce new terms when refactoring; name things like the surrounding code.
- **Deduplicate** actively between related services.
- **Surgical changes**: modify only what the task requires; no unrelated refactoring.
- **Test method names**: `camelCase` only (e.g. `requestTokens`), never underscores.
- **Logout stays local**: never send `action=logout` to MediaWiki, it also logs the user out of their browser
  sessions on the wiki; drop local state (tokens, cached data, cookies) through `LogoutHook` implementations.

## Testing

- Favor integration tests in the Spring context over unit tests: use `@ApiSpringBootTest` (API),
  `@CheckSpringBootTest` (`wpcleaner-lib-check`) or `@GuiSpringBootTest` (GUI) and real beans.
  Each module has its own annotation, so that IntelliJ finds the beans of the module.
- Mock only what is outside the application:
  - MediaWiki: `MockApi*` helpers in `wpcleaner-api/src/testFixtures` (one per endpoint, built on
    `ApiRequestExpectation` and `ApiAnswer`); add one for a new endpoint. Unexpected requests fail the test.
  - System browser: the `DesktopService` `@MockitoBean`.
- Use `BDDMockito` (`given`/`willReturn`, `then(...).should()`) for these boundaries only, never `mock(...)`.
- GUI tests extend `JavaFxTest`: run code with `runOnJavaFx`/`callOnJavaFx`, find controls with `lookup`
  by id (constants in the class that creates the node, kebab-case values), log in with `GuiLogin`.
  Look up nodes created by a layout pass (e.g. `ListView` cells, their context menu) inside `waitForJavaFx`,
  never with a single `runOnJavaFx` lookup: the macOS CI runner lays them out late.
- Shared beans keep state (tokens, tags, current user): log out or reset in `@BeforeEach`.
- Share test data across modules with `testFixtures(project(...))`.
- No tests that only build a record and check its accessors: test records through the analysis or the service
  producing them (e.g. `PageAnalysisTest`).

## Release notes

- One file per version in `releases/`: `vX.Y.Z.md`. The next release is the file whose date is still `$date`;
  if there is none, create `releases/v<next version>.md` by copying `releases/_template.md` and replacing `$version`.
- Every change of interest for the user (new feature, visible change, bug fix) adds a line to the right section
  of the next release notes, in the same commit. Internal changes (refactoring, tests, tooling) don't.
- In New features and Bug fixes, group the lines by theme under `### <Theme>` sub-headings (never `## `,
  which `scripts/release.py` reads as a new section). Reuse an existing theme before creating one; current themes,
  in this order: `Lists of pages`, `Page analysis`, `Check Wiki`, `Linter`, `Bot`.
  Don't repeat the theme in its lines (`* Error 64: …` under `### Check Wiki`, not `* Check Wiki error 64: …`),
  unless the line would no longer make sense without it (`* Bot application`).
- Order the lines logically inside a theme, inserting a new line at its place rather than at the end:
  - `Check Wiki`: general changes first (supported errors, display, menu, suggestions, global fixes, highlighting,
    false positives), then one line per error by increasing error number; a line about several errors goes
    with its lowest error number, after the lines about that error alone.
  - `Page analysis` bug fixes: from the most general (titles, links) to the most specific (templates, tags).
  - Other themes: related lines next to each other, the main feature before its refinements.
- Actions the maintainer must do before publishing the release (screenshots to add or retake on the wiki,
  checks to run…) go in an optional last section `## :clipboard: TODO before release`, one bullet per action.
  Add it when needed, remove an item when it is done and the section when it is empty:
  `scripts/release.py` refuses to release while the section exists.

## Git

- Committing is allowed only on a local branch you create for the task, never on `main`.
- Never push to the remote repository and never open a pull request: the maintainer reviews and publishes.

## Project skills

- `check-wiki-algorithm` – implement a Check Wiki algorithm (error NNN) in `wpcleaner-lib-check`
- `mediawiki-action-api` – implement a MediaWiki action API call (`action=parse`, `action=move`, or an `action=query` module) in `wpcleaner-api`
- `phabricator` – fetch and summarize a Phabricator task (`T123456`)
- `manage-images` – fetch SVGs from Wikimedia Commons, render PNGs, update `ImageCollection`
- `wiki-documentation` – check the user documentation on `Wikipedia:WPCleanerNG` against the code and draft wikitext
- `bot-comparison-report` – compare the bot output with legacy WPCleaner and Check Wiki, explain the differences
- `bot-performance-analysis` – profile a running bot with JFR, compare with the previous profiles
