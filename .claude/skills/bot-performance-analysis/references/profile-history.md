# Bot profile history

Machine: i9-13900H laptop, 20 CPUs (CPUs 0–11 = 6 P-cores with hyperthreads, 12–19 = 8 E-cores).
Runs on frwiki content files (4 files), 20 detector threads, unless stated otherwise.
Percentages of detector CPU come from JFR execution samples of the detector threads.

## 2026-12-05 – before external bzip2

- Throughput from <200k to 650k pages/min after the first algorithm optimizations.
- At 650k: reader-bound. The 4 readers spend ~89% in Commons Compress bzip2, ~12 of 20 detectors idle.

## 2026-12-13 – external bzip2

- The reader uses `bzip2 -dc` from the PATH when present: ×1.5 on a reader-only benchmark (596 s
  instead of 883 s for 4.2M pages), ~17% less total CPU.
- Full run: detectors all busy (~65% each, machine saturated), bzip2 ~70%, readers ~22%.
- Detector CPU: shared analysis ~40% (WikiContainer 26%, getCached ISBN/ISSN 7%, Preprocessor 6%).
- Quadratic hot spots: `SquareBracketElements.of` ~10% (010 and 046), `TextExclusions.contains` in 060.
- A run at 546k pages/min had the same profile: throttling at 95 °C (P-cores ~3.8 GHz instead of 5.4),
  readers ~35% of the time on E-cores.

## 2026-12-14 – hot spots

- CPU on a 150k-page frwiki sample pinned on 2 P-cores: 798 s → 552 s (×1.45), same detections.
- Left (~1% each): configuration parsed per page, `ReferencesTemplates.of`, `CommentedText.commentsBetween`,
  `TextBrowser.Cursor.computeAfter`.

## 2026-12-16 – on battery

- ~400k pages/min with the same thread profile (detectors ~60–65%, bzip2 ~77%), cores at 1.5–2.2 GHz,
  58 °C, AC offline. Check AC and frequencies first when throughput drops.

## 2026-12-21 – after errors 513–535

- Shared analysis ~39% (WikiContainer 21%, getCached 11.6% with ISBN 5.1% and ISSN 2.4%, Preprocessor 6.4%).
- New: 534 `AliasMatcher.match` ~5.6% (`PageAnalysis.getMagicWord`, linear scan); configuration parsed
  per page in recent algorithms ~3.5%.

## 2026-12-22 – after the caches (#469, #470)

- 534 `getMagicWord` 4.4% → 0.02%; parsing in 513/524/514/531/090 gone.
- Shared analysis ~44% (WikiContainer 23%, getCached 13.7%, Preprocessor 7.4%).
- Per-page parsing left ~4% (`ConfigurationParser.splitLine`, `ReferencesTemplates.of`, `getTemplateDefinitions`…),
  then cached by #471. 067 6.3% (top algorithm).

## 2026-12-24 – 19th run, after #471

- On AC, ~2.8 GHz, max 82 °C. Run ~35 min: content files ~16.5 min (≈1M pages/min, inferred from the
  file sizes), live re-check ~18 min.
- Content files: detectors ~55% each, 4 bzip2 ~90% each → close to decompression-bound.
- Detector CPU (`detectors`, 90 s): shared analysis 45.0% (WikiContainer 24.8%, getCached 11.8%,
  Preprocessor 8.4%); getCached: `IsbnTextScanner` 3.6%, `SquareBracketElements` 2.6%, `TextBrowser$Cursor` 1.2%.
  Top algorithms: 067 5.4% (`ReferenceGrouper.findGroupingTag`), 010 2.8%, 003 2.2%, 060 2.1%,
  046 and 016 1.8%, 056 1.6% (`findArrow`). Per-page parsing gone except 067 `CheckAlgorithmParameters.toStrings` 0.4%.
  `java.util.stream` frames on top of 25.6% of the samples.
- Re-check (`recheck`, 60 s): network reads 66.6%, throttle sleeps 12.9%, the rest 20.5% (97% of it page
  analysis). Requests take ~3 s, so the 10 requests/min limit barely applies. Possible gain: prefetch the
  next batch while analysing (≤20%).

## 2026-12-24 – 20th run, after the re-check prefetch (#481)

- On AC, 2.8–3.0 GHz, but up to 100 °C during the content files (throttling, 1.5 GHz seen once).
  Run ~20 min (17:21:20–17:41:36), down from ~35 min: content files ~16.5 min, same as the 19th run,
  live re-check alone ~3.5 min (was ~18 min): most of the re-check now runs during the content files.
- Content files: detectors ~56% each, 4 bzip2 ~89% each, readers ~17% each → close to decompression-bound.
- Detector CPU (`detectors`, 90 s): shared analysis 45.9% (WikiContainer 26.1%, getCached 12.3%,
  Preprocessor 7.5%); getCached: `IsbnTextScanner` 3.8%, `SquareBracketElements` 1.9%, `TextBrowser$Cursor` 1.3%.
  Top algorithms: 067 5.2%, 010 2.7%, 003 2.4%, 060 2.1%, 056, 046 and 016 1.8%. Unchanged since the 19th run.
- Re-check during the content files (two threads now): `current-revision-analysis` busy ~90% (competing
  with the detectors), request thread network 80.8%, throttle 13.5%, rest 5.8%.
- Re-check alone (`recheck`, 60 s): request thread network 70.6%, throttle sleeps 24.5%, rest 4.8%
  (no wait for the analysis); analysis thread 27% CPU → network- and throttle-bound. The time saved
  on analysis partly turned into throttle sleeps.

## 2026-12-25 – 21st run, with 536–545 and the sharing refactorings (#483–#499)

- On AC, 2.8–3.0 GHz, but up to 100 °C during the content files (1.3 GHz seen at the end).
  Run ~34.6 min (15:53:30–16:28:06): content files ~17.5 min (16.5 before), live re-check alone ~17 min
  (3.5 min before).
- Content files: detectors ~59% each, 4 bzip2 ~86% each, readers ~16% each, re-check analysis 67%
  → close to decompression-bound.
- Detector CPU (`detectors`, 90 s): shared analysis 42.7% (WikiContainer 24.5%, getCached 11.1%,
  Preprocessor 7.1%); getCached: `IsbnTextScanner` 3.4%, `SquareBracketElements` 1.9%, `TextBrowser$Cursor` 1.0%.
  Top algorithms: 067 4.9%, new 539 3.5% (`CrossingFormattings.analyze` 2.4%, scans every area for each
  formatting), 010 2.6%, new 544 2.3% (configuration and template titles normalized per page:
  `toStrings` 0.4%, `hasInvalidCharacters` 0.3%), 003 2.2%, 060 1.7%.
- Re-check alone (`recheck`, 60 s): request thread network 79.8%, throttle sleeps 16.2%, rest 4.1%;
  analysis thread 99% page analysis when busy → network-bound.

## 2026-12-25 – 22nd run, after #500, without 541

- On AC, ~2.8 GHz, but up to 100 °C during the content files. Content files ~16 min (38% read after 6 min).
- Content files: detectors ~56% each, 4 bzip2 ~90% each, readers ~16% each, re-check analysis 52%
  → decompression-bound.
- Detector CPU (`detectors`, 90 s): shared analysis 46.8% (WikiContainer 26.2%, getCached 12.4%,
  Preprocessor 8.2%); getCached: `IsbnTextScanner` 3.8%, `SquareBracketElements` 2.1%, `TextBrowser$Cursor` 1.1%.
  #500 confirmed: 067 4.9% → 1.3%, 539 3.5% → 1.3%, 544 2.2% → 0.2%, `ReferenceGrouper` 4.7% → 1.3%
  (`findGroupingTag` 1.2% → 0.04%, the rest mostly `ReferencesLists.of` 0.7%). Same shared work for a
  larger share → detector CPU per page ~9% lower (inferred: 42.7 / 46.8).
- Top algorithms: 010 2.7% (`TitleTemplateLinks.findLink`, `SingleBrackets.removeUnpaired`), 060 2.0%
  (`ParameterScanner.findUnmatchedClosingBracket`), 016 2.0% (`analyzeArea`), 046 1.9%, 056 1.8% (`findArrow`),
  102 1.6%, 063 1.5%, 064 1.4%, 520 1.4%.
- `ReferencesTemplates.findTemplates` 2.1% (regular expressions on every template; 067 0.65%, 003 0.57%,
  078 0.40%), plus 111 0.47% with its configuration parsed per page (`getFieldValues` 0.43%),
  then cached per wiki.
- `java.util.stream` frames on top of 24.4% of the samples.
- Run ~32 min: content files ~16.7 min, re-check ~15 min after them (run 21: ~35 min, re-check ~17 min).
- Re-check (`recheck`, 60 s): request thread network 91.1%, throttle sleeps 7.2% → network-bound;
  analysis thread 99.5% of its CPU in the page analysis.

## 2026-12-25 – 23rd run, after #501

- On AC, ~2.9–3.1 GHz, 86 °C at the start then up to 99 °C during the content files. Content files ~15 min
  (33% read after 5 min).
- Run ~24 min: content files ~15 min, re-check ~8–9 min (541 no longer enabled: fewer pages to re-check
  than the 21st run, ~17 min).
- Content files: detectors ~53% each, 4 bzip2 ~90% each, readers ~16% each, re-check analysis 59%
  → decompression-bound.
- Detector CPU (`detectors`, 90 s): shared analysis 49.3% (WikiContainer 29.2%, getCached 11.0%,
  Preprocessor 9.1%); getCached: `IsbnTextScanner` 4.0%, `TextBrowser$Cursor` 1.4%,
  `IdentifierTemplateScanner` 0.9%, `SquareBracketElements` 0.5%. Detector CPU per page ~5% lower
  (inferred: 46.8 / 49.3).
- #501 confirmed (inclusive): 010 5.7% → 1.95%, 016 2.0% → 0.5%, 046 1.9% → 1.15%, 056 1.8% → 0.9%,
  060 2.0% → 0.9%, 111 1.2% → 0.55%, 520 1.4% → 0.03%, `SquareBracketElements.findElements` 2.9% → 0.5%,
  `TitleTemplateLinks.of` 1.85% → 0.3%, `ReferencesTemplates.findTemplates` 1.7% → 1.3%,
  `IdentifierTextScanner.scan` 1.9% → 1.3% (left: `findNextPrefixBegin` 1.1%, one stop per p/i letter;
  benchmarks of other searches on real texts were not faster).
- Regression: `IdentifierTemplates.scan` 1.9% → 2.5%: `groupingBy` by title rebuilt on each call (0.6%),
  `hasIdentifierParameter` streams over every template (1.3%) → branch `improve-identifier-performance`.
- Top algorithms: 064 1.6%, 090 1.5%, 539 1.5%, 063 1.4%, 010 1.4%, 069 1.3%, 058 1.3%,
  036 1.3% (`findAliases` 1.0%), 102 1.3%, 067 1.3%, 059 1.3%.
- `java.util.stream` frames on top of 27.3% of the samples.
- Re-check (`recheck`, 60 s): request thread network 67.0%, throttle sleeps 28.0% → network-bound;
  analysis thread ~50% busy, 99.3% of its CPU in the page analysis.

## 2026-12-28 – 24th run, after #502 and #504

- On AC, ~3.0–3.3 GHz, 80 °C at the start then up to 93 °C during the content files. Content files ~14 min.
- Content files: detectors ~47% each, 4 bzip2 ~95% each, readers ~17% each, re-check analysis 53%
  → decompression-bound.
- Detector CPU (`detectors`, 90 s): shared analysis 46.6% (WikiContainer 28.0%, Preprocessor 9.5%,
  getCached 9.1%); getCached: `NextCharacterFinder` 1.9%, `TextBrowser$Cursor` 1.6%, `IsbnTextScanner` 1.2%,
  `TagAnalyzer` 0.9%.
- #502 confirmed (inclusive): `IdentifierTemplates.scan` 2.5% → 1.0%, `hasIdentifierParameter` 1.3% → 0.4%.
- #504 confirmed (inclusive): `IsbnTextScanner.scan` 4.0% → 2.85%, 036 1.3% → 0.5%, 058 1.3% → 0.12%,
  503 0.1%, `BehaviorSwitchAnalyzer` 0.01%, `CommentedText` 0.4%, `isProtocolAfter` 0.7%.
- New: `CheckAlgorithmRegistry.isWhitelisted` 2.2%, called for each page and algorithm by `PageErrorsDetector`:
  the record `hashCode()` of `WikiDefinition`, key of the configuration map, iterates the set of hosts
  on each lookup → branch `improve-wiki-definition-hash` (hash code from the wiki code only).
- Top algorithms: 090 1.8%, 539 1.7%, 064 1.7%, 063 1.5%, 069 1.5%, 010 1.5%, 059 1.4%, 067 1.4%,
  each spread over small costs.
- `java.util.stream` frames on top of 24.2% of the samples.
- Re-check (`recheck`, 60 s): request thread network 79.2%, throttle sleeps 15.8% → network-bound;
  analysis thread ~29% busy, 99.7% of its CPU in the page analysis.

## 2026-12-30 – 25th run, after #505 and errors 546–555

- On AC, ~2.8–3.2 GHz, 78 °C at the start then up to 93 °C during the content files. Run ~28 min: content files
  ~17.5 min (24th run ~14 min, cause of the difference not established), re-check ~10.5 min.
- Content files: detectors ~34% each, 4 bzip2 ~92% each, readers ~15% each, re-check analysis 67%
  → decompression-bound.
- Detector CPU (`detectors`, 90 s): shared analysis 45.5% (WikiContainer 27.7%, Preprocessor 9.3%,
  getCached 8.6%); getCached: `NextCharacterFinder` 1.8%, `TextBrowser$Cursor` 1.5%, `IsbnTextScanner` 1.3%,
  `TagAnalyzer` 0.8%.
- #505 confirmed: `WikiDefinition.hashCode` no longer appears, but `CheckAlgorithmRegistry.isWhitelisted` only went
  from 2.2% to 1.9% (inclusive): 1.1% is in the method itself, called for each page and algorithm.
- New: 551 2.8% (regular expression tried from every position), 552 1.5% (`UnclosedBraces.of` 1.3%, all the braces
  collected as soon as a template ends with `}}}`, which ordinary nested templates do), 545 0.9%, 548 and 544 0.3%,
  other new ones ≤0.2% → branch `improve-551-552-whitelist-performance`: 551 ~98 → ~8 µs and 552 ~107 → ~11 µs of CPU
  per page on 2,500 pages, same errors on 21,000 pages; whitelisted algorithms retrieved once per page (not benchmarked).
- Top algorithms: 551 2.8%, 090 1.6%, 064, 552, 539 and 010 1.5%, 067, 059 and 069 1.4%, 063 1.3%, 028 1.2%.
- `java.util.stream` frames on top of 22.7% of the samples.
- Re-check (`recheck`, 60 s): request thread network 74.3%, throttle sleeps 21.6% → network-bound;
  analysis thread ~14% busy, 99.6% of its CPU in the page analysis.

## 2026-12-30 – 26th run, after the 551, 552, whitelist and 539 changes

- On AC, ~3.0–3.3 GHz, 77–82 °C at the start. Content files ~13.5 min (19:20:13–19:33:34; 25th run ~17.5 min).
- Content files: detectors ~47% each, 4 bzip2 ~94% each, readers ~17% each, re-check analysis 65%
  → decompression-bound: the shorter phase can't be credited to the detectors alone.
- Detector CPU (`detectors`, 90 s): shared analysis 47.1% (WikiContainer 28.2%, Preprocessor 9.7%,
  getCached 9.1%); getCached: `NextCharacterFinder` 1.9%, `TextBrowser$Cursor` 1.7%, `IsbnTextScanner` 1.4%,
  `TagAnalyzer` 0.8%.
- Branch `improve-551-552-whitelist-performance` confirmed (inclusive): 551 2.8% → 0.19%, 552 1.5% → 0.19%,
  `isWhitelisted` 1.9% → no longer in the samples.
- Branch `improve-539-misses` (more tags, blocks inside tags, blocks in table cells): 539 1.5% → 2.5%, spread over
  small costs (`TagsCrossingLinks` 0.5%, `BlocksInsideTags` 0.34%, `TagsCrossingBlocks` finders 0.32%);
  `ParagraphAnalyzer.analyze` 0.7%.
- Top algorithms: 539 2.5%, 090 1.7%, 064 1.6%, 010 1.5%, 063, 067 and 069 1.4%, 059 1.3%.
- `java.util.stream` frames on top of 26.2% of the samples.
- Re-check ~11 min (19:33:34–19:44:28; `recheck`, 60 s): request thread network 69.1%, throttle sleeps 26.1%
  → network-bound;
  analysis thread ~20% busy, 99.8% of its CPU in the page analysis.
