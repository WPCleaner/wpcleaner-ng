# Known differences

Causes already established in earlier comparisons. Check a new difference against this list first:
if the pattern matches, cite it instead of investigating again, and re-check only that it still applies
(it may have been fixed). Update this file at the end of each comparison: add new causes, mark fixed ones.

Format: `algo – pattern` → classification, how to recognize it, first seen.

## NG defects

- 004 – FIXED (#234, tag name must end with whitespace, `/` or `>`): `<A, B>`, `<a, d>` (math notation) reported as an `<a>` tag → NG false positive. frwiki 2026-11.
- 013 – FIXED (#234): `#include <math.h>` reported as an unclosed `<math>` tag (MediaWiki renders it as text) → NG false positive. frwiki 2026-11 (2nd run).
- 022 – FIXED (#235): whitespace-only sort key `[[Catégorie:X| ]]` (idiom to sort first) reported: `stripTrailingWhitespace` turns `" "` into `""`; legacy skips keys without a non-space character → NG false positive, ~100% of NG pages. frwiki 2026-11 (2nd run).
- 025 – FIXED (#236): heading preceded by a comment on the same line `<!--x-->=== B ===` not seen (MediaWiki renders it as a heading) → false level jump on the next heading, NG false positive. frwiki 2026-11 (2nd run).
- 008 – FIXED (#237, longer closing run left to T446240): unbalanced title `=== Notes ==`, `== Histoire =` not reported (NG skips any line MediaWiki parses as a heading; legacy reports closing level < opening level) → NG miss. frwiki 2026-11.
- 010 – FIXED: mixed-case file namespace `[[FIchier:…]]`, `[[IMage:…]]` not recognized as image → false unclosed `[[`. frwiki 2026-11.
- 010 – FIXED (#238): template in a link target `[[Lee Enfield {{n°|4}}|…]]`, `[[{{1er|régiment}} …]]` accepted by NG, reported by legacy → NG miss (legacy "only" pages with text `[[`). frwiki 2026-11.
- 002 – FIXED (#242, revert of #240): `<hr width="100">`, `<hr width=100>`, `<hr width="100" />` reported, ~5,550 NG-only pages. `<hr>` attributes are valid; legacy checks attributes only inside `if (HtmlTagType.BR.equals(tagType))`. The legacy page that motivated #240 (*Tobias Salmelainen*) has curly quotes `<hr width=“100”>`, reported as `<hr ` because the tag is malformed → NG false positive. frwiki 2026-11 (3rd run).
- 010 – FIXED (#243, functions excluded from the target check), side effect of #238: magic word in a link target `[[Festival X {{CURRENTYEAR}}]]`, `[[Wikipédia:Le Bistro/{{CURRENTDAY}}_…]]`, `[[{{TALKPAGENAME}}|…]]` reported (`findCurlyBracketElements` includes functions); MediaWiki expands them before parsing links, legacy does not report them → NG false positive, ~51 pages. frwiki 2026-11 (3rd run).
- 032 – FIXED (any kind of space before the colon of a namespace or interwiki prefix): no-break space U+00A0 before the namespace colon `[[Fichier :X.jpg|vignette|…]]` not recognized as a file (MediaWiki normalizes it) → two pipes reported, NG false positive, ~27 pages. frwiki 2026-11 (4th run); fix confirmed in the 5th run (104 → 74 pages).
- 034 – FIXED (`!` and `=` ignored): escape magic words `{{!}}`, `{{=}}` reported (parsed as functions; legacy treats `{{!}}` as a template) → NG false positive, ~162,000 pages. frwiki 2026-11 (4th run); fix confirmed in the 5th run (170,427 → 8,238 pages).
- 036 – FIXED (aliases inside internal links and URLs ignored): redirect alias anywhere in the text: URL fragment `/#redirect`, link anchor `[[Liste des codes HTTP#Redirection|…]]` → NG false positive, 6 of the 8 NG pages. Still reported, like legacy: `<ref>#REDIRECTION [https://…]` (alias before an external link), broken redirect page `#REDIRECT [[Echospace#echospace [detroi…`. frwiki 2026-11 (4th run); fix confirmed in the 5th run (2 pages left, these two).
- 068 – FIXED (prefix nested after a prefix without language followed, like MediaWiki: `w:es:X` is Spanish, `w:fr:X` and `w:Wikidata:` not reported; `[[w:X]]` still English, like legacy): interwiki `w:` mapped to `en` through its URL (`findLanguageInterwiki`): `[[w:fr:X]]`, `[[w:Wikidata:Q…]]` reported as English links → NG false positive, ~1,200 pages. frwiki 2026-11 (4th run); not re-checked in the 5th run (068 no longer in the frwiki output).
- 064 – FIXED (numeric character references decoded before checking unsafe characters): `[[12 mars|12&#8239;mars]]` not reported (`#` of `&#…;` taken as an anchor) → NG miss. Fix confirmed in the 5th run (`&#160;`, `&#039;`, `&#x20;`, 6 more pages).
- 090 – FIXED (reported without replacement, `oldid`, `diff` or `curid`, opened in the browser): revision link `index.php?oldid=…` without title not reported (legacy misses it too) → NG miss, 1 page. frwiki 2026-11; fix confirmed in the 5th run (*Margit Saad*).
- 010/046 – FIXED (link with an invalid title no longer counted as a link: 010 reports its `[[`, 046 its `]]` or `{X]]`; both suggest `[[hébreu|hébraïque]]` for a single `{` or `}` without pipe; namespace-only `[[Projet:]]`, rendered as text, also reported): `{`, `}`, `<`, `>` in a link target `[[hébreu{hébraïque]]` (MediaWiki renders text) not reported: since #303 an invalid title keeps the link, without page title → NG miss, 1 page (*Problèmes*), confirmed with `try`. frwiki 2026-11 (6th run); fix confirmed in the 7th run (*Problèmes* reported under 010 and 046).
- 051/053 – FIXED (`localinterwiki` read from the interwiki map; a local interwiki prefix is removed and the rest parsed as after a leading colon, like MediaWiki `TitleParser`: `[[fr:X]]` internal link, `[[fr:en:X]]` interwiki link, not checked in a run yet): `[[fr:X]]` on frwiki reported as a language link: `fr` is `localinterwiki` in the interwiki map, so MediaWiki makes it a local link (`action=parse`: `links`, not `langlinks`). `Interwiki` has no `localinterwiki` field and `SquareBracketElementFactory` (lines 77-84) makes every interwiki with a language a `LanguageLinkElement` → NG false positive, 1 page (*Théâtre national d'opérette… Ion Dacian*), reproduced with `try`. Also concerns other users of language or interwiki links. frwiki 2026-11 (7th run).
- 010/046 – FIXED (interwiki links filtered like internal links in `SquareBracketElements.of`, not checked in a run yet): template in an interwiki link target `[[Commons:Fichier:… {{N°|218}} ….png|…]]`: `SquareBracketElements.of` filters template/invalid targets for internal links only, interwiki links always count as links → NG miss vs legacy, 1 page (*Carnaval de Paris*), inferred (what MediaWiki renders not checked). frwiki 2026-11 (7th run).
- 091 – FIXED (piped links, image `lien=` also in galleries, timeline links, free URLs cut at the first `{`, `}` or `|`): piped external link `[https://en.wikipedia.org/wiki/X|Text]`, `lien=https://de.wikipedia.org/…` in an image or a gallery, timeline `link:https://en.wikipedia.org/…`, free URL followed by `}` or `|` (`<ref>{https://de.wikipedia.org/…}</ref>`, `[https://en…/X|[[:en:X|Y]]` without closing bracket, parsed as a free link) not reported → NG miss, 17 pages. frwiki 2026-11; fix confirmed in the 5th run (+37 pages: every piped link and image link, not only the 17).

## NG right, legacy wrong

- 002 – tag inside `<nowiki>` reported by legacy only.
- 005 – `<!--->`, `<!-->` do not close the comment (MediaWiki searches `-->` after `<!--`) → NG only.
- 014 – broken attribute quote `<syntaxhighlight lang="cpp>`…`</syntaxhighlight>` renders as paired tags; legacy reports the closing tag → legacy only. frwiki 2026-11 (2nd run).
- 010 – line break inside a link target `[[Altair 8800⏎|Altair]]` → NG only (bulk of NG-only 010).
- 010 – brackets inside `<math>`/`{{math}}` in link or image text (`[[#…|<math>k \in ]0;1[</math>]]`), or inside a broken template in link text → legacy only (inferred). frwiki 2026-11 (3rd run).
- 008 – heading followed by two comments `=== X ===<!-- a --><!-- b -->`: legacy accepts only one comment reaching the end of the line (`analyzeLine`) → legacy only. frwiki 2026-11 (3rd run).
- 008 – attribute quote never closed earlier in the page (`<ref name ="X/>`, `<gallery mode="packed>`): legacy no longer sees the following headings as titles and reports them → legacy only (inferred). frwiki 2026-11 (3rd run).
- 008 – `=== Liens externes= ==` (level-2 heading for MediaWiki) → NG only. frwiki 2026-11 (3rd run).
- 017 – duplicate category written with an entity (`R&amp;B` vs `R&B`) → NG only.
- 018 – category starting with a letter without uppercase form (`[[Catégorie:ɮ]]`, `ʕ`) reported by legacy and Check Wiki → legacy only (inferred). frwiki 2026-11 (2nd run).
- 048 – self-link with leading colon on category pages `[[:Catégorie:X|…]]` (legacy compares with the colon) → NG only, namespace 14.
- 048 – self-link in a tag attribute (`<gallery caption="…[[X]]…">`) → NG only (mostly taxon pages, ~59 pages in ns0).
- 038 – epigraphic notation `<i=E>`, `<u=O>` rendered as text by MediaWiki, reported by legacy → legacy only. frwiki 2026-11 (4th run).
- 064 – no-break, thin or narrow space in link text (`[[12 mars|12&nbsp;mars]]`, `&thinsp;`, U+202F): MediaWiki links `[[12&nbsp;mars]]` to *12 mars* and displays the character (checked with `action=parse`), the replacement keeps it → correct detection. frwiki 2026-11.
- 022 – space before the colon of the category namespace `[[Catégorie :X]]`, `[[ Catégorie:X]]`: a category for MediaWiki, recognized by NG since the 032 fix; legacy `PageElementInternalLink.java:199-203` does not trim the namespace name, so `isPossibleName("Catégorie ")` fails, the text stays an internal link and never reaches `PageElementCategory` → NG only ("LEGACY DOES NOT DETECT"), 20 pages. frwiki 2026-11 (5th run).
- 046 – line break in a link or file target `[[Hô Chi Minh-Ville⏎|Saïgon]]`, `[[File:X.jpg⏎|vignette|…]]`: NG reports the `]]` (and the `[[` under 010) → NG only, ~520 pages. frwiki 2026-11 (6th run).
- 046 – `[` inside a link target `[[Catégorie:X[Australie]]` → NG reports `[Australie]]`, NG only, 11 pages (mostly ns14). frwiki 2026-11 (6th run).
- 046/010 – `{` only in the fragment `[[X#Extension à ℂ \ {1}|…]]` (MediaWiki strips the fragment first) → legacy only (inferred). frwiki 2026-11 (6th run).
- 010 – parser functions in a link target `[[{{#time: j F|…}}]]`; `[[` inside `<nowiki>` → legacy only. frwiki 2026-11 (6th run).
- 043/047 – template with a line break or `[` in its name (`{{Lien⏎web|…}}`, `{{Infobox X⏎tipo=…⏎|…}}`, `{{unité[45000|tonnes}}`): MediaWiki renders the braces as text, NG reports the `{{` (043) or `}}` (047); no legacy page, sample correct. frwiki 2026-11 (6th run).
- 054 – legacy is line-based (`CheckErrorAlgorithm054`: every raw line starting with `*`, walks back from the line end), NG uses list items. Legacy only: `<br>` at line end but the item goes on in a multi-line `<ref>`, template, table cell or comment (airport tables, `extrait :<br />⏎{{citation bloc|`) → 24 pages; NG only: item ending with `<br>` on a later line (list inside `<ref>` ending `<br></ref>`, `* {{Ouvrage⏎…⏎}} <br>`, `* X.<ref>⏎…</ref>.<br />`) → 46 pages. Check Wiki is line-based too (its 054-only pages are the same). Arguable: `[[X|X<br /><br />]]` at the end of an item. frwiki 2026-11 (7th run).
- 051/045 – language link with a prefix in another case or a space around the colon (`[[IA: être]]`, `[[BBC : Bodas…]]`, `[[de :X]]`, `[[En :X]]`): a language link for MediaWiki, recognized by NG since #322 → NG only, 6 pages (051), 1 page (045). frwiki 2026-11 (7th run).
- 064 – `<br>` at the end of link text `[[X|X<br>]]` (legacy off-by-one `length() - 3`) → NG only.

## Scope decisions (to ask the maintainer, not to fix)

- 002 – line break inside a void tag `<br⏎/>`, `<br /⏎>` → NG only.
- 030 – deactivated on frwiki (priority 0 in `Projet:Correction syntaxique/Traduction`): no legacy page, Check Wiki 0, NG 135,000 pages (icons, flags, logos); NG also checked categories, legacy articles only (FIXED (#239): main namespace only). DECIDED: 030 removed from `check.yaml`. Other priority 0 algorithms may raise the same question. frwiki 2026-11 (2nd run).
- 034 – `#chart` and `#related` ignored (DECIDED: meant for articles). Still reported like legacy: `#property`, `#section`, `#section-h`, `int`, date magic words; `#invoke`, `subst`, `safesubst` are warnings in legacy and NG has no level (like 087); template parameters `{{{width|370}}}`, `{{{float|none}}}` (~106 pages, mostly category pages). frwiki 2026-11 (4th run).
- 035 – gallery lines with options: empty caption `X.jpg|`, `alt=` only, `lien=`, `page=` reported by NG; legacy reports only lines without any option (`line.getOptions().isEmpty()`) → NG only, ~6,150 pages on frwiki. frwiki 2026-11 (4th run).
- 068 – deactivated on frwiki (priority 0), like 030: 38,000 NG pages, Check Wiki 0. frwiki 2026-11 (4th run).
- 064 – link to another namespace / leading colon `[[:Catégorie:X|Catégorie:X]]`; comment inside the link; category sort key equal to the category name → NG only.
- 067 – `?` or `!` before a reference (astronomy infoboxes `Sdm?<ref name="ned"/>`); punctuation between references in a list-defined block `{{Références|références=…}}` → NG only, Check Wiki lists almost none.
- 046 – template in a link target `[[{{1er|régiment}} …]]`: legacy reports `[[` under 010 and `]]` under 046, NG only `[[` under 010 → 51 legacy-only 046 pages. DECIDED: 046 must be consistent with 010 (same rule for what is a link), so it must also report the `]]`. IMPLEMENTED (`SquareBracketElements`, shared by 010 and 046), confirmed in the 7th run (legacy-only 046: 57 → 9). frwiki 2026-11 (6th run).
- 053 – language links on file pages inside `{{Information}}` (`Crée par [[en:User:X|X]]`, `[[en:File:X.png]]`, 19 ns6 pages): the fix is a leading colon, not moving them after the categories. frwiki 2026-11 (7th run).
- 056 – stray comment end `-->` (`[[Catégorie:X]] -->`, mostly ns6) reported as an arrow; the fix is to remove it, not `→`. frwiki 2026-11 (7th run).
- 059 – `<br>` at the end of `{{Information}}` parameters on file pages (218 ns6 pages), Check Wiki lists them too. frwiki 2026-11 (7th run).
- 049 – portal index categories `Catégorie:Portail:X/Articles liés` with `<h2 style="…">` banners (3 pages). DECIDED: reported, as NG does. frwiki 2026-11 (6th run).
- 086/090 – wikitext pasted from rendered HTML `[[//fr.wikipedia.org/wiki/Fichier:…|lien=…]]` reported under both.
- 087 – URL parameters outside parsed external links (`&number=`, `&level=`, `&pid=`, `&region=`), file names, plain text `Text&Music` → same prefix logic as legacy, but legacy reports them as warnings and NG has no level.
- 091 – file description pages (`Source = https://en.wikipedia.org/wiki/File:…`), ~80% of NG pages on frwiki.
- Whitelists – legacy does not apply whitelist entries to titles with a namespace (category pages listed by legacy, whitelisted for NG: "page whitelisted for NG").

## Timing and stale data

- Check Wiki 003 – listed pages without any `<ref>`: stale Check Wiki entries. frwiki 2026-11.
- Check Wiki 011 – entity inside a URL; NG and legacy both ignore URLs. frwiki 2026-11.
- Check Wiki 090 – not external links to the wiki: broken protocol (`https//`, `https : //`, `Jhttps://`, URL glued to a word), URL without protocol (`fr.wikipedia.org/w/…`, `%20fr.wikipedia.org/…`), URL inside an archive URL (`web.archive.org/web/…/https://fr.wikipedia.org/…`); also a URL with a second `#` (`&#x20;` after the fragment, rejected by `URI`) → Check Wiki false positives, 13 of the 14 Check Wiki-only pages. frwiki 2026-11 (4th run).
- Check Wiki 091 – not links to an article of another language: URL without protocol (`[en.wikipedia.org/…`, `url=it.wikipedia.org/…`), URL inside another URL (`%20https://en…`, in a query or a path), URL glued to a word, URL as the text of an internal link (`[[:en:X|https://en.wikipedia.org/wiki/X]]`), interwiki followed by a URL `[[:nl:https://nl.wikipedia.org/…]]`, wiki without language (`www.wikipedia.org`) or root URL (`ko.wikipedia.org`) → Check Wiki false positives, 10 of the 13 Check Wiki-only pages NG does not detect. frwiki 2026-11.
- Check Wiki 086 – listed pages without any `[[http…`/`[[//…` link in the current text: stale. frwiki 2026-11 (6th run).
- Check Wiki 027 – partial list (15 pages for 2,000+ NG detections of numeric entities `&#x2013;`, `&#201;`…). frwiki 2026-11 (2nd run).
- Check Wiki 028 – tables closed by templates (`{{Boîte déroulante/fin}}`, `{{Col-fin}}`, `{{…/fin}}`) counted as unclosed: Check Wiki false positives, ~1,800 pages. frwiki 2026-11 (2nd run). Reported by NG as false positives since then (`CW only ∩ FP` column).
- 003 – legacy reports the `<ref>` text, so a page fixed by adding `{{Références}}` after the legacy re-check is classified "NG DOES NOT DETECT": check the page history. frwiki 2026-11 (2nd run).
- Harness – `out.tsv` offsets are UTF-16 indexes into the text after the first line (the title line of the input file).
- Classifier – a generic reported text (`<br>`, `</small>`) makes "reported text still in current page" meaningless: check NG detections on the content file text in `harness/out.tsv` (054: 4 and 055: 2 "NG DOES NOT DETECT" pages were timing). frwiki 2026-11 (7th run).
- Check Wiki 056 – `<=` (lower or equal), `=>` in `<tt>`, timeline text `"<-----…--->"`: not arrows or ignored areas. frwiki 2026-11 (7th run).
- Unexplained (7th run): 046 *Louise de Grande-Bretagne* (legacy `]]`); 059 Check Wiki-only *Florine Gaspard*, *Leboncoin*, *Deportivo La Corogne*.
- Unexplained (6th run, still in the 7th): legacy reports 010 `[[` and 046 `]]` on links with `&` in the target (*Jumeaux siamois*, *Bibliothèque Sainte-Geneviève*), cause not found in `PageElementInternalLink`.
- Classifier – a page fixed by completing the reported text (`=== Notes ==` → `=== Notes ===`) is classified "NG DOES NOT DETECT", because the old text is a substring of the new one: timing. frwiki 2026-11 (4th run).
- "page edited after NG run", "no error at all in content file (never re-checked)", "page absent from content file", "fixed since", "legacy listed it first, removed at a later re-check", "error introduced after the dump" → timing, no investigation needed.

## Reporting format (same page, different text)

- 010 – `[[Catégorie:X|Y]`: NG reports the broken link, legacy the next one; NG reports the whole image when its caption has an unpaired bracket.
- 017 – NG reports only the duplicate occurrence, legacy every occurrence.
- 028 – legacy lists every `{|`, `|}` and closing template of the page, NG only the unclosed `{|`.
- 566 – NG also reports `<abbr>` containing a link, long `<abbr>`, and `title="A>B` attribute values.
- 064 – legacy extends the text to following punctuation and quotes (`[[X|''X'']]'',''`).
- 046 – legacy reports `]]` only; NG `]]`, or `[X]]`/`{X]]` when it finds the opening bracket.
- 055 – NG reports the outer `<small>` and stray `</small>`, legacy the nested `<small>…</small>` (163 pages). frwiki 2026-11 (7th run).
- 090 – legacy includes a trailing `.` or `)` in the URL, and the `text:` part of timeline entries.
