# WPCleaner NG bot

The bot runs maintenance tasks on a wiki without any graphical interface.
It doesn't need JavaFX and the same jar runs on every system.

## Installation

Run the [launcher](../../wpcleaner-launcher/README.md) with `--install-bot`: it installs or
updates the bot, writes a start script and stops without starting anything.
Run it again to update the bot, or after moving the launcher.

| System  | Start script                                                        |
|---------|---------------------------------------------------------------------|
| Linux   | `~/.local/share/wpcleaner-ng/bot/wpcleaner-ng-bot.sh`               |
| Windows | `%LOCALAPPDATA%\WPCleanerNG\bot\wpcleaner-ng-bot.cmd`               |
| macOS   | `~/Library/Application Support/WPCleanerNG/bot/wpcleaner-ng-bot.sh` |

Java options can be given with the `JAVA_TOOL_OPTIONS` environment variable
(for example `-Xmx4g`).

## Usage

```
wpcleaner-ng-bot.sh --wiki=fr --script=check.yaml [--script=other.yaml...]
                    [--content-folder=<folder>] [--output-folder=<folder>]
```

- `--wiki` (required): code of the wiki, as in the list of wikis of WPCleaner NG (`fr` for the
  French Wikipedia). The bot logs in with the credentials configured for this wiki in
  `credentials.yaml` or `credentials.json` of the `.wpcleaner` folder of your home folder.
- `--script` (required, repeatable): YAML file describing what the bot does.
  Several scripts are run one after another.
- `--content-folder`: folder holding the
  [MediaWiki Content File Exports](https://wikitech.wikimedia.org/wiki/MediaWiki_Content_File_Exports)
  of `mediawiki_content_current`, organized by wiki and then by date
  (default `mediawiki_content_current` in the current folder).
- `--output-folder`: folder where the results are written (default `wpcleaner-bot-output` in
  the current folder).

A folder starting with `~/` is in your home folder (`--content-folder=~/dumps`): the shell
doesn't expand `~` after `=`, so the bot does it.

The exit code is `0` on success, `1` on failure and `2` for invalid arguments or scripts.

API requests are limited to 3 per minute, or 10 per minute when the account is in the `bot` group.
Accounts with the `apihighlimits` right retrieve 500 pages per request instead of 50.

## Scripts

A script holds a list of `tasks`, each with a `type`:

```yaml
# Comments are allowed
tasks:
  - type: processContentCurrent
    namespaces: [0]          # optional, main namespace by default
    report:
      - 17                   # Check Wiki algorithm, in the namespaces of the task
      - algorithm: 48        # Check Wiki algorithm with its own namespaces
        namespaces: [0, 104]
```

### processContentCurrent

The bot streams the most recent `mediawiki_content_current` files of the wiki: in
`<content folder>/<wiki>/<date>`, the most recent date with a `SHA256SUMS` file, which lists the
files to read.

For each page, the bot runs the Check Wiki algorithms listed in `report`, even if they are
inactive on the wiki, but skips pages in their whitelists. When errors are detected, it retrieves
the current revision of the page and analyzes it again.

Results are written in the output folder, `frwiki-2026-11-01` being the wiki and date of the files:

- `frwiki-2026-11-01-errors.jsonl`: one line per page with errors still present, with the page
  id, its current title and the errors.
- `frwiki-2026-11-01-false-positives.jsonl` and `frwiki-2026-11-01-warnings.jsonl`: same format,
  for the detections considered as false positives or reported as warnings, which are not in the
  lists of pages.
- `frwiki-2026-11-01-error-017.txt`: for each algorithm, the list of pages in wikitext, sorted by
  namespace and title, ready to be copied between the `BOT` comments of the Check Wiki pages.

### fix

The bot applies the automatic fixes of Check Wiki algorithms to a list of pages and saves them.

```yaml
tasks:
  - type: fix
    namespaces: [0]                  # optional, all namespaces by default
    sources:                         # read one after another, pages not deduplicated
      - type: localFiles             # internal links of local wikitext files
        files: [list.txt, "lists/*.txt"]
      - type: checkWiki              # pages listed on Check Wiki (algorithms up to 500)
        algorithms: [48]
      - type: wikiPages              # internal links of wiki pages
        pages: ["Projet:Liste"]
      - type: categoryMembers        # members of categories
        categories: ["Catégorie:Ville"]
        depth: 1                     # optional, 0 (direct members) by default
      - type: lint                   # pages with lint errors of a category
        category: missing-end-tag
        maxErrors: 10000             # optional, follows the continuation up to this number of errors, a single request by default
      - type: abuseFilter            # pages of the last entries of the log of an abuse filter
        abuseFilter: 241             # number of the filter
        maxEntries: 500              # optional, number of log entries read, 500 by default
    changes:
      algorithms: [17, 48]           # main algorithms
      additionalAlgorithms: [64]     # optional, applied only when main algorithms fixed something
      formatting: true               # optional, automatic formatting, true by default
    comment: Correction syntaxique   # beginning of the edit summary
    simulate: false                  # optional, true writes the fixed pages locally without saving
```

File paths are relative to the current folder, and their last part may contain `*` patterns.
Links are read from the wikitext itself, without the links added by templates.

The log of an abuse filter is read from the most recent entry, and each page is processed once.
`maxEntries` counts the entries before the pages are deduplicated and restricted to the `namespaces`
of the task, so fewer pages may be processed.
The account needs the right to see the details of the abuse log (`abusefilter-log-detail`, given to
autoconfirmed accounts on French Wikipedia), and more rights for private filters: otherwise
the source lists no pages and the reason is logged.

A page is saved only when the main algorithms fixed something, after up to 3 passes of fixes,
with the comment followed by the fixed algorithms in the edit summary.
Pages excluding the bot with `{{nobots}}` or `{{bots}}` are skipped, and the task stops when the
account is blocked. After each save, algorithms without errors left are marked as fixed on Check Wiki.

Results are written in the output folder, `fr` being the wiki code:

- `fr-fix-report.txt`: one line per saved page, with its new revision (or `simulated`) and the
  fixed algorithms.
- `fr-fix-simulation/`: with `simulate`, the fixed text of each page.

Both are emptied when the first `fix` task of a run starts, and the following `fix` tasks of the
same run add to them.

### additionalAlgorithms

The bot keeps a list of additional algorithms for the following `fix` tasks of the run, which
apply them with the `additionalAlgorithms` of their own `changes`.

```yaml
tasks:
  - type: additionalAlgorithms
    algorithms: [64, 566]            # replaces the list of a previous additionalAlgorithms task
  - type: fix
    ...
```

## Development

- Tests: `./gradlew :wpcleaner-application-bot:test`
- Jar: `./gradlew :wpcleaner-application-bot:bootJar` (result in `build/libs`)
