---
name: bot-performance-analysis
description: Profile a running WPCleanerNG bot (content files and live re-check phases) with JFR, find where the CPU and the time go, and compare with the previous profiles. Use when the user asks to analyze the bot performance, profile a bot run, or explain a change of throughput.
argument-hint: "[phase]"
---

# Bot performance analysis

The bot (`wpcleaner-application-bot`) is started by the maintainer; this skill only observes it.
Never stop or restart it, and never change its JVM options.

A run on the current content files has two phases:

- **Content files**: one reader thread and one `bzip2 -dc` process per dump file (`ContentFileReader`,
  `ExternalBzip2`), a pool of detector threads analysing each page (`PageErrorsDetector.detect`).
  It is limited either by the decompression (bzip2 near 100%) or by the detectors (all near 100%).
- **Live re-check**: one thread (`CurrentRevisionChecker`) sending the requests for the current
  revisions and texts of the pages with errors, throttled by `RequestThrottle`, and one thread
  (`current-revision-analysis`) analysing a batch of texts and writing the errors while the next
  batch is requested. Since 2026-12-24 (before, one thread did both, one after the other).

## Steps

All commands: `python3 -I .claude/skills/bot-performance-analysis/scripts/perf_tool.py <command> …`
(read the docstring with no argument). Recordings go to `<scratchpad>/perf/`.

1. `status`: bot pid and JDK, machine state, bzip2 readers with the percentage read of each file.
   Check the machine first, it explains most throughput changes (see the history):
   - AC offline or a low average frequency (on battery: 1.5–2.2 GHz) → throughput down to ~60%;
   - temperature near 95 °C → throttling;
   - the laptop is hybrid (P-cores and E-cores): multi-core throughput varies by ±15% between runs.
   No bzip2 process while the bot runs → re-check phase.
2. `threads <pid> 10`: CPU per thread group. Detectors and bzip2 both near 100% → saturated machine;
   bzip2 near 100% and detectors lower → decompression-bound; detectors near 100% → analysis-bound.
3. `record <pid> <scratchpad>/perf/<name>.jfr 90` (60 s is enough in the re-check phase).
   One recording at a time; it costs a few percent of CPU.
4. Content files phase: `detectors <file.jfr>`. It reads the recording as a stream (never convert it
   whole to JSON: 4 GB for 90 s). Categories, by the innermost matching frame:
   - `SHARED WikiContainer`, `SHARED Preprocessor`: the page analysis shared by all algorithms;
   - `SHARED getCached`: elements cached per page, by cached element (`IsbnTextScanner`…);
   - `CheckAlgorithmNNN`: the algorithm's own work, with its hottest methods.
   The first algorithm to ask for a shared analysis (e.g. 009 for `getCategories`) appears high in the
   inclusive list: that time belongs to the shared analysis, not to the algorithm.
5. Re-check phase: `recheck <file.jfr>`: share of network reads, throttle sleeps and the rest (CPU),
   and what the CPU does, for each of the two threads. The request thread waiting for the analysis
   (`BackgroundAnalysis.awaitCompletion`) means the analysis is the limit; the analysis thread
   mostly idle means the network is.
6. Compare with [references/profile-history.md](references/profile-history.md): what is new, what
   moved, what disappeared after a change. Read the code of a new hot spot before naming a cause.
7. Add the profile to the history (date, run, machine state, phases, top categories), in the same
   format, as an uncommitted change unless the user asks for a branch.

## Rules from earlier decisions

- Judge a code change by CPU per page (same sample, same pinned cores), not by multi-core throughput:
  the bot will run on Toolforge with at most 2 CPUs per pod, where total CPU per page is the limit.
- No parallel bzip2 decompression (no gain on 2 CPUs) and no parallel API requests (API etiquette).
- Report findings and candidate changes; change the code only when the user asks, on a task branch.

## Report

In the answer: machine state, phase and its limit (decompression, analysis or network), the top
categories with their share, what changed since the previous profile, and the candidate improvements
with their expected gain. Give the full path of the recordings.
