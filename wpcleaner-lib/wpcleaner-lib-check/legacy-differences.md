# Intended differences with legacy WPCleaner and Check Wiki

Design choices made when porting a Check Wiki algorithm: what NG does differently on purpose.
Differences observed in bot comparison runs, and their status, are in
`.claude/skills/bot-comparison-report/references/known-differences.md`.

One section per error, in number order. Add or update the section of an error in the same commit as the change.

Not ported for the moment, for all errors: the `category` parameter and the list of pages of the tracking category it names (used in legacy by errors 524, 527, 528, 529 and 530).

## 002 – `<br>`/`<hr>` with incorrect syntax

- A line break inside `<br>` or `<hr>` is reported, with an automatic fix.

## 018 – category first letter small

- A lowercase name is not reported when the category namespace is case-sensitive (e.g. Wiktionary): there it names
  a different category.
- Letters are compared as whole Unicode characters and capitalized with title case. A letter with no capital form,
  like `𝔞`, is not reported.
- A category with an empty name (`[[catégorie:]]`) is ignored.
- The sort key is kept exactly as written. Legacy trimmed spaces from non-empty sort keys.

## 021 – category in English

- English wikis are recognized by the local name of the category namespace instead of by checking for enwiki.
- No "Check category" action to look up the English category: check errors only carry replacements.

## 022 – category with space

- The fix doesn't capitalize the first letter of the name. Legacy did it even on wikis where the first letter is
  case-sensitive, which could change the category. Error 18 already covers lower-case names.
- Categories containing an HTML comment (`[[Catégorie: Paris<!-- x -->]]`) are not reported: the category element
  doesn't keep the original target text, so the fix would delete the comment.

## 027 – Unicode syntax

- `&233;`, `&x41;` (no `#`): not reported, they are not entities (legacy reported them).
- `&#X41;` (uppercase `X`): reported, as MediaWiki decodes it (legacy didn't).
- ASCII punctuation (`&#42;`, `&#34;`…): suggested only, often used to escape wiki syntax or attributes
  (legacy: automatic).
- Invisible characters (`&#8206;`, `&#173;`, `&#8204;`, `&#8201;`…): not reported, the raw LRM and soft hyphen would
  be flagged by error 16 (legacy replaced them automatically).
- Comments, `nowiki`, `pre`, `syntaxhighlight`…: ignored (legacy analyzed them).
- Very long numbers: ignored (legacy overflowed `int`).
- Code points above U+FFFF: correct character (legacy cast to `char`).
- `&#142;`: `Ž` (Windows-1252), legacy suggested a control character.

## 028 – table without correct end

- The enwiki templates work. Legacy kept `@@HasNewline@@` in the template name, so they never matched.
- `<table>` tags are checked against the ignored areas at the right position.
- The `|}` that closes a parser function or a parameter is not counted as a table end. Legacy only handled templates.
- Only unclosed starts are reported. Legacy also listed the correctly paired elements.

## 029 – gallery without correct end

- The page analysis pairs tags like MediaWiki, so in `<gallery> <gallery mode="packed">…</gallery>` the second tag is
  the unclosed one, while legacy flagged the first. The merge starts from the unclosed tag and looks at the tag just
  before it, and only merges when that previous tag is a closed start tag.
- Identical tags give one suggestion instead of two identical ones.
- Automatic fix of `</gallery >`, shared with the other unclosed-tag errors.

## 030 – image without description

- No fix is suggested. Legacy only opened dialogs asking for a description or alt text, which have no equivalent in NG.
- Reported only in the main namespace.

## 032 – double pipe in a link

- Ignored pipes come from the page analysis instead of counting `[[` and `{{`: pipes in comments, `<nowiki>`,
  `<math>` or tag attributes are not reported.
- A link to a file with a leading colon (`[[:Fichier:A.jpg|a|b]]`) is reported, because MediaWiki also displays the
  pipe there.

## 033 – HTML text style element `<u>`

- A `<u>` around blank text gets a deletion suggestion instead of "replace with the blank text".
- Talk pages are not reported, like the other tag algorithms.

## 034 – template programming element

- Legacy's "Expand" suggestion, which calls the API to expand the wikitext, is not implemented.
- `{{PAGENAME}}` suggests the title without its namespace, which is what PAGENAME displays. Legacy suggested the full
  title.
- For `{{{x|a|b}}}`, `a` is suggested. Legacy offered nothing when there was more than one `|`.
- Functions inside `<timeline>` are not reported: the page analysis doesn't treat timeline content as wikitext,
  like MediaWiki.

## 037 – title with special letters and no DEFAULTSORT

- The title is checked without its namespace, and the sort key is built from it.
- The first letter of the sort key uses title case instead of upper case.
- The two line breaks for a redirect are added even when the fix isn't automatic.
- `general_defaultsort` is accepted with or without the final colon.

## 038 – HTML text style element `<i>`

- Like error 26, tags are also reported in non-talk namespaces other than articles (User, etc.).
- Legacy 38 doesn't skip `<score>` and legacy 26 does: both follow the same NG rule.

## 042 – HTML text style element `<strike>`

- Legacy only checks articles. Like errors 40 and 41, tags are also reported in non-talk namespaces other than
  articles (User, etc.).
- Tag attributes are kept in the suggestions (legacy dropped them).
- A self-closed `<strike/>` gets a deletion suggestion (legacy suggested `<del>` or `<s/>`).

## 043 – template without correct end

- The URL suggestion is `[https://…]` instead of legacy's `{https://…}`.
- The search for an end is not limited to the enclosing template: MediaWiki closes the innermost `{{` first, so an
  unclosed `{{` can't be inside a template. Only the `<ref>` limit is kept.

## 044 – heading with bold

- Bold is found by the bold/italic analysis, which follows MediaWiki's rules. Legacy counted every `'''` in the
  heading: apostrophes that MediaWiki doesn't render as bold (`== ''l''' ''a'' ==`) are not reported.
- Bold inside any extension tag is skipped (legacy: only inside `<ref>`).
- The fix edits the heading as written instead of rebuilding it, so spacing and unbalanced `=` signs are kept.
- The page-wide fix applies the first fix of each error, even when it isn't automatic, as for error 48. Legacy
  applied only the automatic ones.

## 045 – duplicate links to other languages

- The kept link is not reported with a "correct" level: only the links to delete are reported, as for error 17.
- Links inside templates or parser functions need a manual fix (the legacy bot deleted every duplicate).
- Targets differing only by underscores and spaces are duplicates.

## 046 – square brackets without correct beginning

- Unmatched `[[` check: legacy inverts it (bug). The intended rule is applied, and `[[` in comments or other areas
  without wiki syntax is skipped.
- The `[http://…]` protocol suggestion is dropped: legacy never reached it, the external link case already covers it.
- The search for an opening stops at the start of the enclosing `<ref>`, as in error 43.
- Unmatched single `[`: brackets inside images, categories and other links are ignored.
- Automatic fixes only in the main namespace.
- The legacy rule for `[[{{…}}]]` is dropped: the page analysis detects these as internal links.

## 047 – template without correct beginning

- Extra braces after a parameter are reported (`{{{b}}}}}`). Legacy skipped any `}}` followed by a `}`.
- The `}` ending a table (`|}}`) is not part of a `}}`. Legacy reported it and suggested deleting the `}}`, which
  would have broken the table.
- The search for an opening stops at the start of the enclosing `<ref>`, as in errors 43 and 46.
- External link fix: templates in the URL are kept, and so is the original separator before the link text. Legacy
  encoded every brace and rebuilt the link.

## 049 – heading written with HTML tags

- A heading is suggested only when the tag is alone on its line and its content fits on one line. Otherwise the error
  is reported without a suggestion, because `== Title ==` in the middle of a line isn't a heading.
- `<h7>`–`<h9>` are reported without suggestion: MediaWiki headings stop at level 6.
- Talk pages are skipped, like the other tag algorithms (`UnwantedTags`). Legacy checked every namespace.

## 056 – arrow as ASCII art

- The expression (first parameter) of `#expr` and `#ifexpr` is ignored.

## 058 – heading in capitals

- Only the displayed heading text is checked: language links, categories, comments, tags, behavior switches and link
  targets are ignored, also for the count of 10 capitals (differs from legacy and Check Wiki).

## 060 – template parameter with a problem

- A template nested in a parameter is checked on its own, not again as part of the parameter of the outer template.
  Legacy reported the same `]` once per template level. As a result, the content of an ignored template
  (`{{math|]0,1]}}`) is also ignored when it is nested in another template.
- A `[` left open by a nested template matches a `]` written after it in the parameter
  (`{{Prononciation API|{{nowrap|[a}}b]}}`), as on the rendered page.
- All the tags whose content isn't wikitext are skipped, not only the legacy list (`math`, `chem`, `nowiki`, `score`,
  `source`, `syntaxhighlight`).

## 064 – link equal to its text

- Texts differing from the target only by entities (`[[12 mars|12&nbsp;mars]]`) are still reported.
- Suggestions dropping a comment of the link are manual.
- Interwiki links whose text is the link as written (`[[:en:Paris|en:Paris]]`, `[[wikt:chat|''wikt:chat'']]`) are
  reported, like Check Wiki does: legacy checks internal links only.
- A dot alone before the text (`[[Annette Wieviorka|.Annette Wieviorka]]`) is reported, like Check Wiki does, except
  before a file extension of up to 4 letters or digits (`[[PDF|.PDF]]`) or a number (`[[280 British|.280 British]]`):
  legacy never reports it.

## 066 – image caption fully in small

- Text after the last closing `</small>` prevents the report: legacy didn't check it, so it reported
  `<small>a</small> b` and its replacement deleted ` b`.
- The error covers the caption instead of the whole image.

## 069 – ISBN with wrong syntax

- Links to any special page around an ISBN are reported, not only links to `Special:BookSources`.
- Errors nested in another error, or with the same area, are reported once.
- An ISBN that is part of a link to ISBN followed by a number is reported only once, by the linked prefix detection.
- Spaces at the end of the value after a linked prefix are trimmed.
- The automatic template fix is not offered when the value contains markup or follows an extra prefix
  (`[[ISBN]] ISBN 2266111566`): the text fix is suggested instead.
- A correction replacing letters by digits is not suggested when the value still contains other letters.
- Not ported: ISBN range checks, search engine suggestions, "help needed" templates and comments, the interwiki
  variant that legacy never reaches, the `reason` parameter (it only explains the error).

## 070 – ISBN with wrong length

- An ISBN with a help request or followed by a comment is reported as an error: NG has no warning level.
- Search engine actions of the legacy GUI (OCLC, LCCN, ISSN, similar ISBNs) are not ported.
- Extra fields of help-needed templates (fourth field and after) are added as `name=value`, or as the next positional
  parameter, instead of raw text.

## 071 – ISBN with wrong position of X

- Same warning level difference as 070.
- A template parameter containing a function on a Template page is ignored.

## 072 – ISBN-10 with wrong checksum or outside assigned ranges

- Same warning level difference as 070.
- The legacy messages ("The checksum is {0} instead of {1}"…) and search engine actions are not ported.
- A template parameter containing a function on a Template page is ignored; legacy reports it.
- An ISBN with a misplaced X and no matching range (e.g. `6700X00009`) gets `reason_no_range`. Legacy formats the
  checksum reason with a NUL character as the computed checksum.

## 073 – ISBN-13 with wrong checksum or outside assigned ranges

- Same warning level difference as 070, and same Template page exclusion as 071/072 (legacy computes it but never
  uses it).
- Not ported: legacy texts; search actions (OCLC, LCCN, the ISSN search for the 977 prefix, 978/979 swaps, the
  ISBN-10 without 978).

## 074 – link without target

- New suggestion to keep only the text; legacy offered only `[[text]]`.
- No suggestion for a link with only spaces as text (`[[ | ]]`); legacy offered `[[ ]]`.

## 076 – link with encoded space

- The internal link suggestion is built with `InternalLinkBuilder`, which simplifies `[[A%20B|A B]]` into `[[A B]]`.

## 077 – image caption partially in small

- Legacy checked only text before a small tag, so it missed `<small>Vue de</small> Lyon` (reported by legacy
  error 66): reported by error 77.
- The error covers the caption instead of the whole image, like error 66.

## 078 – reference list duplication

- The kept reference list is not reported (legacy reported it at warning level): it is a related area instead.
- Templates are matched only at the beginning of a template.
- The `group` value is trimmed (`group=" n "` and `group=n` are the same group).

## 079 – external link without description

- A bare URL in a reference is skipped only when it is in a template inside the reference (legacy: inside any
  template), so `{{Infobox|site=<ref>https://example.com</ref>}}` is reported.
- Spaces after a link in a reference don't stretch the reported area.
- The description is not pre-filled with the title of the page at the URL (legacy fetched it).

## 080 – external link with a line break

- Internal links, images and templates in the description are skipped as a whole: a `]` inside `[[Link]]` doesn't
  end the description, and a line break inside a template or an image caption doesn't trigger the error (MediaWiki
  expands the template first).
- Joining lines puts a space where the line break was; legacy deleted the line break (`Title\nmore` → `Titlemore`).
- A link with a `]` and no line break before it is not reported. Legacy reported it with a suggestion that changed
  nothing.

## 081 – reference duplication

- Duplicates are split only by a references element of the same group; legacy split them by any references element.
- A reference alone between references elements, with the same content as references before them, is a false positive,
  its previous occurrence and the references elements highlighted (legacy ignored it, Check Wiki reports it).
- The name is chosen apart from the kept reference: a real name of a removed duplicate is preferred to a generated
  name (`:0`, `ref_auto_1`, which legacy did not recognize), the kept reference and its short references being renamed;
  each automatic replacement keeps the page valid on its own, so the renaming takes up to three passes.

## 082 – link to other wiki project

- New "External Viewer" suggestion.
- No empty replacement for a link without target (`[[wikt:]]`).
- As in legacy, links like `[[w:es:Madrid]]` or `[[aen:London]]` are reported by both 68 and 82.

## 083 – first title of level 3 or more followed by a lower level

- "Edit table of contents" is also offered when the first title gets a replacement, as in errors 7, 19 and 25.
- A title inside a template makes the replacement manual (legacy only checked the `=` signs).

## 084 – section without content

- The level limit uses the title's overall level. Legacy used the number of `=` at the start of the title: this only
  differs for titles with a different number of `=` on each side, like `== a ===`.

## 085 – tag without content

- No `center_templates` parameter (frwiki sets `Centrer|1`): unreachable in legacy, the template is only offered when
  the content holds a tag from an "ignored" list that is empty (all its entries are commented out).
- Attribute names are matched without regard to case.
- A tag holding only no-break spaces (U+00A0 or `&nbsp;`, e.g. colour legend boxes) is a false positive: the spaces give
  the box its width. Legacy treated them as blank and Check Wiki reports them.
- The bracket check also applies when only one character follows the tag before the end of the page (legacy skipped
  it).

## 088 – DEFAULTSORT with a space at first position

- The fix only removes the spaces in the value. Legacy rebuilt the whole function as `{{name:value}}`, losing extra
  parameters (`|noerror`), comments and modifiers.

## 089 – DEFAULTSORT without a space after the comma

- Commas inside comments, templates, functions and parameters of the sort key are skipped. Legacy reported them
  (e.g. `{{DEFAULTSORT:Doe<!-- a,b -->}}`).
- The fix only changes the text around the comma. Legacy rebuilt the whole function as `{{name:value}}`, dropping
  extra parameters (`|noerror`) and comments.
- The fix is automatic only in the main namespace, like the other algorithms. Legacy made it automatic in every
  non-talk namespace except User.
- Only the first comma is checked, like legacy: `Doe, John,Jr` is not reported.

## 092 – heading double

- The first title of a duplicate is a related area ("First title") of the error, instead of a separate error with the
  legacy "correct" level.
- A duplicated section that can be deleted is reported over the whole deleted area (title and content up to the next
  title or the final categories), with a "Delete section" replacement and the other title as related area
  ("Kept title"). Legacy reported the second title and only removed the section in its global automatic fix. When the
  first section is the one deleted, the error is on the first title.
- When the two titles differ by a final colon, the deletion is manual. Legacy deleted automatically and kept the title
  without the colon.
- The deletion is automatic only in the main namespace, and manual when a title is inside a template or the page has
  `noinclude`/`includeonly`/`onlyinclude` areas. Legacy used the encyclopedic namespaces and its "unreliable titles"
  flag.

## 093 – external link with double http://

- The replacement keeps the raw text of the link (spaces, comments and text after the URL) and only replaces the double
  prefix. Legacy rebuilt bracketed links as `[URL text]`.
- Doubled prefixes with nothing after them are reported (`[http://http:// a]` and `[http://http: a]`, replaced with
  `[http:// a]`). Legacy required a character after the prefixes, so it took `http:/` as the second prefix of
  `http://http://` and suggested `[http:/// a]`.
- Prefixes separated by a comment (`[http://<!-- -->http://example.com]`) are reported, the replacement removes the
  comment and is never automatic.

## 094 – reference tags with no correct match

- Unmatched tags get a manual suggestion to remove them. Legacy offered no suggestion.
- `</ref>` with any whitespace before `>` (also a line break) is fixed automatically, shared with the other
  unclosed-tag errors. Legacy only handled a space.
- Tags are paired like MediaWiki: an end tag with attributes (`</ref name="a">`) doesn't close the reference, both
  tags are reported.

## 095 – editor's signature or link to user space

- Links get a manual suggestion to replace them with their displayed text. Legacy offered no suggestion.
- A line of `ignore_templates` with only a template name ignores the links anywhere in that template. Legacy dropped
  such lines and only used lines with parameters.

## 096 – TOC after first headline

- A table of contents inside the first heading (`== a __TOC__ ==`) is reported. Legacy only reported those after the
  end of the first heading.
- Names of `templates` are compared like MediaWiki titles (case-sensitive except the first letter, `_` same as a
  space). Legacy ignored the case of the whole name.

## 097 – material between TOC and first headline

- Pages without heading are not reported: MediaWiki displays no table of contents on them. Legacy reported a table of
  contents followed by any text up to the end of the page.
- Comments between the table of contents and the first heading are ignored: they are not displayed. Legacy reported
  them like any other text.
- Names of `templates` are compared like MediaWiki titles (case-sensitive except the first letter, `_` same as a
  space). Legacy ignored the case of the whole name.

## 100 – list tag (`<ol>`, `<ul>` or `<li>`) with no correct match

- Unmatched tags get a manual suggestion to remove them, as for 094. Legacy offered a suggestion only for `<li>`
  items it could close at the end of their line.
- Self-closing `<ul/>` and `<ol/>` are reported, like `<sub/>` and `<sup/>` (098, 099); `<li/>` only outside a
  list, like an unclosed `<li>`. Legacy considered self-closing tags complete.
- Only `<li>` start tags are closed at the end of their line. Legacy also offered it for `</li>`, producing
  `</li>…</li>`.
- A `<li>` start tag beginning a `#` or `*` list item (`#<li value="29">`, used to number an item) is not
  reported, as by Check Wiki: MediaWiki puts it in the list, leaving a hidden empty item before it. Legacy
  reported it.
- New `templates` parameter: templates starting a list item (`{{Numérotation|7}}` outputs `<li value="7">`).
  A `</li>` after such a template on the same line, without list tag between them, is a false positive, the
  template highlighted in orange. Check Wiki doesn't report it either; legacy reported it.

## 101 – ordinal number inside `<sup>`

- Spaces around the suffix and the replacement of the `replacements` parameter are ignored (`2nd = {{2nd-en}}`), and
  an entry without replacement is skipped. Legacy kept the spaces: a space before `=` prevented the match, a space
  after it went into the suggestion.
- When the configured replacement is the ordinal itself, it is suggested only once.

## 102 – PMID with wrong syntax

- Templates asking for help on a PMID (`pmid_help_needed_templates`) are not ported.
- No suggestion when the value contains other characters than digits: legacy suggested the same incorrect value (`PMID 123 456`).
- Comments are skipped anywhere in a template parameter, and spaces before a trailing comment are accepted: legacy reported `12345 <!-- c -->`.
- Values accepted as written (`accept_this_as_written_prefix`/`suffix`) and values in `{{#invoke:…}}` or built by a function in a template page are ignored, like for the other identifiers.
- The suggestion to move a PMID out of an external link text also handles a PMID repeated in the text, like for ISBN.
- The `[[PMID#` anchor check is dropped: with the PMID separator characters, legacy could never reach it.

## 103 – pipe magic word (`{{!}}`) inside an internal link

- `{{!}}` is found as the `!` magic word, also written with spaces (`{{ ! }}`), and the link around it comes from
  the page analysis. Legacy searched the text for `[[` and `]]` around the `{{!}}` template.
- A `{{!}}` following another `{{!}}` in the link is reported without replacement, like one following a `|`. Legacy
  replaced both: `[[A{{!}}B{{!}}C]]` became `[[A|B|C]]`.
- A `{{!}}` inside a template, a parser function or a parameter in the link (`[[A|{{T|x{{!}}y}}]]`) is a false
  positive: it separates the parameters of the transclusion. Legacy reported it.
- The replacement is not automatic when only spaces follow the `{{!}}` in the link: `[[A|]]` would trigger the pipe
  trick when saved.

## 104 – unbalanced quotes or empty name in a reference tag

- Detection relies on the page analysis: a `<ref>` tag whose attributes are parsed correctly is not reported. A
  parsed `<ref>` is reported when an attribute has no value, or its `name` is empty, or its `name` or `group` has
  unbalanced quotes (`<ref name="a>`) or is followed by a quote (`<ref name=a">`). Legacy scanned the text only.
- Mixed quotes (`<ref name='a">`), probably a user mistake, are reported as unbalanced quotes: legacy checked one
  kind of quote at a time and reported nothing.
- Tags inside `<code>` are ignored, like comments and `<nowiki>`.
- `<ref` and `name` are found whatever their case (`<REF NAME="a>`).
- A start tag with only an empty name (`<ref name="">`) is replaced with `<ref>` automatically.
- No suggestion for an empty name in a self-closing tag (`<ref name="" />`): legacy suggested `<ref>`, turning
  it into a start tag without end.
- A name with characters other than letters, digits and ` -_,.` is also recovered after a quote right after the
  equal sign (`<ref name="a:b>` gives `<ref name="a:b">`): legacy gave no suggestion.
- A reference name tag inside a `<ref>` tag that is not reported otherwise (`<ref n<ref name="a" />`, MediaWiki
  reads the whole as one tag) reports the enclosing tag, without suggestion: legacy reported nothing.
- An unquoted name between typographic quotes (`<ref name=“a”>`), valid for MediaWiki but probably meant as
  straight quotes, is reported with straight quotes suggested, automatically for `“` and `”`.
- The `group` attribute is checked like `name` for unbalanced quotes (`<ref group="a>`) and typographic quotes:
  legacy checked only `name`.
- Extra `/` or quotes between the last attribute and the tag end (`<ref name="a"" />`, `<ref name="a"//>`) are
  reported, and removed automatically, except a `/` in a start tag (`<ref name="a"/ >`, maybe meant as
  self-closing): legacy reported nothing.

## 105 – heading should begin with "="

- Spaces and tabs after the closing equal signs are ignored, and the last line of the text is analyzed: legacy
  reported only equal signs directly followed by a new line.
- A line made only of equal signs (`==`, `====`) is not reported: legacy reported it, without suggestion.
- A line that doesn't start with `=` gets a manual suggestion with a heading at the level of the closing equal signs
  (`History ==` → `== History ==`); legacy had no suggestion for it. Suggestions are built like the other heading
  suggestions (`== History ==`), and they don't keep the spaces of the line.
- The legacy suggestion removing extra equal signs inside a balanced heading isn't ported: a line with as many
  opening as closing equal signs is a correct heading, which legacy reported only when its analysis didn't see it
  as a heading.
- Table cells are ignored also on the first line of the text.

## 106 – ISSN with wrong syntax

- Legacy bug fixed: the auto-format templates were read from the auto-dash list.
- Text suggestions are dropped: in legacy they changed nothing.
- The correction for a prefix outside a template is dropped: legacy could never reach it.
- No fix when the cleaned value isn't 8 characters long, so comments are not broken.
- No fix when the value contains markup (`<b>…</b>`, `<br>`): legacy turned `<b>03785955</b>` into `03785955<`.
- Trailing commas are removed: legacy produced `0378-5955,`.

## 107 – ISSN with wrong length

- As in legacy, the ISSN special values are not applied.
- ISSNs inside a help-needed template are reported as errors (legacy: warnings), as for 070–073.

## 108 – ISSN with wrong checksum

- Only ISSNs in a valid place are reported, like 072, 073 and 107. Legacy also reported an ISSN in a link URL.
- ISSNs inside a help-needed template are reported as errors (legacy: warnings), as for 070–073 and 107.
- No search engines (similar ISSN, OCLC, LCCN), like 072 and 073.

## 111 – reference after the last references list

- Every reference after the last references list is reported (legacy reported only the last one).
- A reference needs a later references list of its own group: a `<references group="n" />` doesn't display the
  references of the default group (legacy counted any references tag for any group).
- A reference is reported only when it comes after a references list, so a page whose only list is for another
  group is left to the other algorithms (legacy reported its last reference).
- Templates without a group count for every group, templates with a group (`group` field, legacy `Name|group`)
  only for the references of that group, as in legacy.
- Templates are matched by their exact name, with the namespace and first letter normalized, as in legacy.

## 112 – bad or deprecated CSS attributes

- Bad attributes and generated identifiers are also detected in table, caption, row and cell attributes. Legacy
  looked only in tags. When the attribute is alone in a cell, the cell separator `|` is removed with it.
- Deprecated properties (`-moz-border-radius`, `-moz-box-shadow`, `-moz-column-count`…) are detected in the style of
  every tag and table. Legacy limited the column properties to `<div>`, and reported `-moz-border-radius` as a table
  attribute instead of a style property.
- A deprecated property is removed automatically when the standard property is declared in the same style, otherwise
  it is renamed to the standard property (manual). Legacy removed only the property name, leaving its value.
- `-moz-linear-gradient(` is detected in property values, with a manual suggestion removing the declaration. Legacy
  never matched it.
- Not ported: replacing the column properties with the column templates of the wiki (`COLUMNS_TEMPLATES`).
- Attributes come from the page analysis, like the attributes of tags: attributes inside comments are ignored, values
  between backslash-escaped quotes (`style=\"…\"`) are analyzed, and in tables the attributes stop at the first text
  that isn't an attribute (a stray quote, `=`, `<`…).

## 503 – internal link in title

- Titles are those found by the page analysis: a title written in a comment or a `<nowiki>` tag is not a title, so
  its links are not reported.
- Same behavior otherwise: every internal link in a title is reported, with its displayed text as a manual suggestion.

## 504 – reference in title

- The template names are used as written in the configuration, without the namespace and first letter normalization
  of legacy.
- Only references with a start and an end tag are considered, like legacy (`getCompleteTags`).

## 505 – image without alternative description

- An alternative description is the `alt` parameter (in any alias of the wiki) with a non-blank value, taken from the
  parameter analyzed by the page analysis. Legacy took the text after the first `=` of the parameter.
- Gallery images are not analyzed, as in legacy (only images with the `[[File:…]]` syntax).
- No replacement is suggested, as in legacy.

## 506 – reference with a numeric name

- Same detection as legacy: a `ref` tag, with content or self-closing, whose `name` attribute is made only of digits
  once trimmed; the whole tag is reported and there is no suggestion.
- Tags come from the page analysis, so `ref` tags inside comments are ignored.

## 507 – gallery without caption

- Only complete galleries (opening and closing tags) are reported, as analyzed by the page analysis: galleries in
  `<nowiki>`, comments or without closing tag are ignored. Legacy looked at every opening tag.
- The `caption` attribute is searched whatever its case, as in legacy; a blank value counts as no caption.
- No suggestion, as in legacy.

## 508 – missing template

- The list of missing templates comes from the page analysis window, not from the text: when a page is loaded for
  analysis and the algorithm is active on the wiki, one `generator=templates` request lists which templates of the
  saved page don't exist. Legacy did the same with `getTemplates()` filled by its full analysis.
- The list belongs to the analysis of the page (`MissingTemplates`, kept by `PageAnalysis.withText` when the text is
  edited) and is dropped with it: a template added by editing the text is not reported until the page is reloaded.
- The bot, working from dumps, never loads this data: it reports nothing (no request per page, no false positive).
- Templates are matched by their normalized title (namespace, case of the first letter, underscores), a transclusion
  from another namespace (`{{:Foo}}`) is matched with its own namespace.
- Like legacy, `<noinclude>`, `<includeonly>` and `<onlyinclude>` are not interpreted, and there is no replacement.

## 509 – internal link could be compacted

- The link trail is the wiki's own (`linktrail` of the site information, `[a-z]+` on English Wikipedia), letters when the wiki doesn't give it. Legacy took all the letters, so `[[A|b]]é` was compacted into `[[A|bé]]` on English Wikipedia, where `é` is not part of the link.
- Links with an empty text (`[[A|]]s`, unresolved pipe trick) are not reported. Legacy reported them and built `[[A|s]]`.
- A link is compacted with the same builder as the other algorithms: when the compacted text is the target followed by a link trail (`[[Paris|Pari]]sian`), the result is the simple link (`[[Paris]]ian`).
- The leading colon of the link is kept.
- Image links are not reported (not internal links in the page analysis, legacy reported them when followed by letters).
- The replacement is marked automatic, as the legacy automatic fix, which compacted every link.

## 510 – non-working pipe trick

- The two identical suggestions of the legacy link to a section (`[[A#B]]` twice) are merged into one, with the legacy automatic flag.
- When the expansion of the pipe trick in a reference or gallery gives the plain link (`[[A#B|]]` expands to `A#B`), only the plain link is suggested, automatic as the expansion.
- The leading colon of the link is kept in every suggestion.
- Automatic replacements are only offered for pages of the main namespace (legacy: articles).
- Links in a `<ref>` or `<gallery>` are found with the complete tags of the page analysis, instead of the surrounding tag.

## 513 – internal link inside external link

- The internal link reported is the first one inside the text of the external link, as analyzed by the page analysis. Legacy looked only at the internal link where its own external link analysis stopped, at the first `]`.
- The error always covers the whole external link, and every suggestion rewrites the whole link.
- Text is never moved out of the URL: looking back for the text before the internal link stops at the end of the URL, and the patterns of `texts_after` stop at the closing `]` and are used only when they match some text.
- Empty `texts_before` entries are ignored. Legacy matched them everywhere.
- The fix is manual as soon as text remains between the extra text and the closing `]`. Legacy built broken suggestions when a `[` or `{` followed.
- Moving the internal link before the external link is not suggested when no text would be left in the external link.
- Extracting a template from the link text (`extraction`) stops at the beginning of the link text.
- A template replacement is used only when it is not empty. In `template_params`, legacy built `{{|…}}` for an empty replacement.
- In `template_params`, the error starts at the beginning of the parameter value, positional parameters are found by their number, and template names are matched with the wiki normalization (namespace, first letter, underscores).
- Not ported: following redirects in `links_first`, `links_last` and `links_full`, the special list of the `wikilink-in-extlink` linter category, and external links without the closing `]` (not external links in the page analysis).

## 514 – missing named reference

- The group of every reference, definition or use, is its `group` attribute, else the group of the surrounding `<references>` tag or references template (`general_references_templates`), as for error 81. Legacy used only the `group` attribute for the uses, so a self-closing reference inside `<references group="n">` was looked up in the default group.
- Names and groups are trimmed, as in MediaWiki; a reference with an empty `name` is not a named reference.
- References with a start tag and no end tag are ignored, as in legacy.
- `ref_by_template` names are accepted only for references of the default group, as in legacy. Templates are matched with the wiki normalization (namespace, first letter, underscores), and template groups (`+Group` in the legacy property, `group:` in YAML) can be used. In YAML, the reference names are the `parameters` of each entry.
- Suggestions: the short references of all the names defined in the page, sorted by group then name, at most 40 followed by `...`, never automatic, as in legacy.

## 515 – title linked in text through redirect link

- The redirects to the page come from the page analysis window, not from the text: when a page is loaded for analysis and the algorithm is active on the wiki, one `prop=linkshere` request (`lhshow=redirect`) lists the redirects to the saved page. Legacy used the redirect information of the links of the page, filled by its full analysis.
- The list belongs to the analysis of the page (`RedirectsToPage`, kept by `PageAnalysis.withText` when the text is edited) and is dropped with it: a redirect created after the page was loaded is not reported until the page is reloaded.
- The bot, working from dumps, never loads this data: it reports nothing (no request per page, no false positive).
- Links are matched with the normalized title of the redirect (namespace, case of the first letter, underscores), whatever the namespace of the page.
- A redirect to a section of the page is reported too, as the redirects listed by MediaWiki do not tell the section.
- Suggestions as in legacy: the displayed text, or the displayed text in bold, never automatic. A link in an image map reports its whole line, with a deletion when the line holds only the link (shared with error 48).

## 516 – `<br />` tags in main namespace

- No difference with legacy: every `<br>`, `</br>` and `<br />` tag outside comments, nowiki and other ignored areas is reported in the main namespace, with no suggestion.

## 518 – nowiki tags in main namespace

- Reported only in the main namespace, as in legacy.
- Not ported: the `abuse_filter` parameter and the special list of pages built from the abuse log, the replacement of a URL with the URL templates (`general_url_templates`) and the exclusion of tags already reported by errors 553, 554, 555 and 565 (not implemented yet).
- A `<nowiki/>` alone in the text of an internal link (`[[A|<nowiki/>]]`) suggests removing the whole link, as in legacy. In other cases, the suggestions replace the tag with a space or remove it. Legacy also offered replacements of the whole link for the tag range, which duplicated the link.
- Only spaces are removed at the beginning of the content of a tag placed at the start of a line, as in legacy.
- The templates of the `apostrophe_template`, `asterisk_template`, `open_sb_template` and `close_sb_template` parameters replace every matching character of the content, ignoring empty names. The legacy `close_dsb_template` and `open_dsb_template` settings of French Wikipedia were not used by legacy and are not ported.
- No suggestion is automatic, as in legacy.

## 520 – weird characters in main namespace

- The pawn (♙) is detected as well as the snowman (☃). Legacy declared the pawn in a comment only, although the description of the error on frwiki names both. This will cause differences in the bot comparison.
- Not ported: the `abuse_filter` parameter and the list of pages built from the abuse log.

## 521 – date format in templates

- Templates are matched with the wiki normalization (namespace, first letter, underscores), and template groups (`+Group` in the legacy property, `group:` in YAML) can be used, with the general template groups. Positional parameters are found by their number.
- In YAML, each entry of `templates` gives its `template` names, its `group` names, its `parameters` (one or several) and its `formats`. Lines for the same template and parameter add their formats together.
- The error covers the trimmed value. Legacy went up to the next `|`, trailing spaces included.
- A value with only comments, references and spaces is not reported. Legacy reported it.
- Month names (`MMM` or longer): the longest name of `months` is matched. Legacy took the first one in the list, so `Jun` before `June` rejected `June 2020`.
- Long years (`yyy` or longer): at most 9999, as in legacy, but a number too large for an integer is rejected. Legacy accepted it.
- `''` in a format requires a quote in the value. Legacy skipped it without checking the value.
- Formats that cannot be read (quote or `{{` not closed) are ignored, and are not listed in the suggestions.
- Suggestions: the expected formats, as information, as in legacy.

## 522 – empty title

- A title is empty when its text holds only spaces, comments and empty nowiki tags (`<nowiki />`, `<nowiki> </nowiki>`), as in legacy.
- A nowiki tag with text (`== <nowiki>a</nowiki> ==`) makes the title not empty. Legacy skipped every nowiki tag, whatever its content, and reported the title.
- An equal sign left in the text of the title (`== = ==`, `=== ==`, `====`) is text displayed by MediaWiki, so the title is not reported. Legacy stopped at the first equal sign and reported these titles. This will cause differences in the bot comparison.
- Suggestion as in legacy: remove the title with its line break, never automatic.

## 523 – duplicated image

- Images are compared by their normalized title (namespace aliases, first letter, underscores), so `[[File:A.jpg]]`, `[[Image:a.jpg]]` and a gallery line `A.jpg` are the same image. Legacy compared the names as written, and missed gallery lines without a namespace.
- Only later occurrences are reported, with the first one as a related area. Legacy also reported the first occurrence, as a warning.
- SVG images are ignored whatever the case of the extension (`.SVG` too). Legacy ignored only `.svg`.
- `min_size` (default 64) is compared with the width only (`100x200px` is 100 wide). Legacy removed every non-digit, reading `100x200px` as 100200. Images with a height only (`x200px`) are not filtered.
- Images with a page (`page=2`) and narrow images are ignored in galleries too. Legacy read neither parameter in galleries.
- A gallery image covers its whole line, its parameters included. Legacy covered only the name.
- These differences may appear in the bot comparison.

## 524 – duplicate template argument

- Argument names are compared trimmed and without comments, as MediaWiki does. Legacy compared the names as written.
- An argument with an empty name (`|=a`) is a named argument. Legacy counted it as a positional argument.
- Only the earlier occurrence of a duplicate is reported, with the later one as a related area. Legacy also reported the last occurrence, as a warning, and suggested removing it when it was empty.
- `ignore` accepts template groups (`+Group`) and several templates or parameters separated by commas, like `identical`. In YAML, `identical` and `ignore` entries give their `template` names, their `group` names, their `parameters` and their `values`.
- Not ported: the `category` parameter and the list of pages of the tracking category.
- Suggestions as in legacy: the other value as information, the removal of the earlier occurrence when both values are equal, identical or ignored, or when it is empty, and its replacement by a comment when it has a value and a name that is not a number.

## 525 – useless span tag

- Spans with an `id` or a `class` (other than the `cx-segment` class) are reported as warnings, as legacy did: ignored by the fixes and the error count, and listed by the bot in its warnings file instead of the list of pages.
- Attribute names are compared case-insensitively, and the `cx-segment` class is compared trimmed. Legacy compared them as written.
- Unclosed `<span>` tags are not reported. Legacy tested for them, but only looked at complete tags, so it never reported them.
- `anchor_templates` is shared with error 2 (`AnchorTemplate`): legacy lines `template|parameter|automatic`, or YAML entries with `template`, `parameter` and `automatic`, replaced by the general anchor templates when the algorithm has none.
- Same rules as legacy otherwise: main namespace only, only the outermost useless span of nested spans, attributes of the wiki (language, direction) or with an empty value are useless but never removed automatically, and the removal is automatic only when all attributes are translation tool garbage (`class="cx-segment"`, `data-segmentid`, `contenteditable`).
- An anchor template replacement is automatic only for a span whose only attribute is an `id` not starting with `mw` or `cite`, with an anchor template flagged as automatic.
- These differences may appear in the bot comparison.

## 526 – incorrect date link

- Legacy reported a link followed by `{` (a help request template already added) as a warning; it is a plain error here, without levels.
- The years are read as numbers up to `max_length` digits, capped at 18 digits, so that a large `max_length` can't overflow.
- Not ported: the `abuse_filter` and `dump_analysis` parameters and the special list of pages built from them.
- `min_length`, `max_length`, `min_below` and `min_above` keep the legacy defaults (3, 4, 1, 1). In YAML, `ask_help` entries give a `label` and a `text`.
- Same rules as legacy otherwise: the displayed text is a year followed only by spaces or `.,:;`, the target starts with a year followed only by a space and words without digits, the error extends over the letters and digits following a link whose text is a year alone, and the replacement completing the year (`[[2005|200]]5`) is automatic.
- A help request is automatic only for the first `ask_help` entry, when its text is a template, in the main namespace, with a character other than `{` after the link, and a link target without `#`, `(` or `)` and without text glued to the link. Legacy also required the page to be an article, which the main namespace test now covers, and failed with an exception when the glued text ended the page.
- These differences may appear in the bot comparison.

## 527 – reference with different content

- Legacy reported every reference of the name, the first one as correct (not an error), the others as errors; here the first reference is a related area of the others, which are the errors (when contents differ), and without levels.
- References are compared by their content without surrounding spaces; when only the surrounding spaces differ, the references with surrounding spaces are reported with an automatic trimming, and the others are not reported. Legacy reported all of them.
- A reference with a blank content (spaces only) is ignored, as an empty one; legacy ignored only empty contents.
- The group is the one of the `<references group="...">` tag or references template surrounding the reference when it has no `group` attribute; legacy read only the `group` attribute. Names are compared trimmed.
- The suggestions list the other contents as information, as legacy.
- When the contents differ only by the formatting of their templates (spaces around named parameter values, order of the parameters, case of the first letter or underscores in the template name), every reference but one is replaced with a short reference (`<ref name="..." />`), automatically when references templates are configured, outside the user namespace and when no replaced reference is in a list of references; the kept reference is chosen as for error 81 (in a list of references first). Legacy had no replacement ([T300345](https://phabricator.wikimedia.org/T300345)).
- When only some references have equivalent contents, those that can be replaced with a short reference get it as a manual replacement.
- Not ported: the `category` parameter and the list of pages of the tracking category.
- These differences may appear in the bot comparison.

## 528 – PMID magic link

- Magic links come from the page analysis, which follows the MediaWiki rules (`PMID` followed by spaces or non-breaking spaces and digits, outside links, comments and non-wiki tags), and only when the wiki still has PMID magic links enabled; legacy used its own PMID syntax check (`isCorrect`).
- A magic link inside the value of a PMID template parameter (`pmid=PMID 123`) is not reported, as legacy ignored PMIDs found in template parameters; the PMID templates and `pmid_ignore_templates` settings decide which parameters count.
- A magic link inside the value of a template parameter listed in `general_magic_links_ignore_parameters` (lines `template|parameter`, positional parameters by their number, also when the magic link is nested in another template of that value) is not reported: MediaWiki makes no magic link when the template doesn't render the parameter as wikitext (an HTML anchor like `id` of `{{Ouvrage}}`, an external link text like `titre` of `{{Lien web}}`). Legacy had no such setting; it skipped most ISBNs at the start of a parameter value by a quirk of its syntax check.
- The replacements are never automatic, as in legacy: the suggested PMID templates (`general_pmid_templates`), then the interwiki links (`general_pmid_interwikis`).
- Not ported: the `category` parameter and the list of pages of the tracking category.
- These differences may appear in the bot comparison.

## 529 – ISBN magic link

- Magic links come from the page analysis, which follows the MediaWiki rules (`ISBN` followed by spaces or non-breaking spaces and an ISBN-10 or ISBN-13 with optional separators, outside links, comments and non-wiki tags), and only when the wiki still has ISBN magic links enabled; legacy used its own ISBN syntax check (`isCorrect`) and an external link check.
- A magic link inside the value of an ISBN template parameter (`isbn=ISBN 978...`) is not reported, as legacy ignored ISBNs found in template parameters; the ISBN templates (`general_isbn_templates`, `ISBN|1` when not set), the help needed templates and `isbn_ignore_templates` settings decide which parameters count.
- A magic link inside the value of a template parameter listed in `general_magic_links_ignore_parameters` (lines `template|parameter`, positional parameters by their number, also when the magic link is nested in another template of that value) is not reported: MediaWiki makes no magic link when the template doesn't render the parameter as wikitext (an HTML anchor like `id` of `{{Ouvrage}}`, an external link text like `titre` of `{{Lien web}}`). Legacy had no such setting; it skipped most ISBNs at the start of a parameter value by a quirk of its syntax check.
- The automatic replacements (`automatic` parameter, lines `template|prefix|suffix`; in YAML a list of objects with the fields `template`, `prefix` and `suffix`) are applied in the order of the lines, like legacy; a line is used only when its template is one of the suggested ISBN templates (legacy reported an error without replacement for a template that is not suggested, and did not try the next lines).
- The text around the ISBN (parentheses and `<small>` tags) is kept by the second suggestion of each replacement, also for the interwiki links (legacy offered the interwiki links only as a replacement of the whole area, dropping the parentheses and tags).
- Not ported: the `category` parameter and the list of pages of the tracking category.
- These differences may appear in the bot comparison.

## 530 – RFC magic link

- Magic links come from the page analysis, which follows the MediaWiki rules (`RFC` followed by spaces or non-breaking spaces and a number, outside links, comments and non-wiki tags), and only when the wiki still has RFC magic links enabled; legacy used its own RFC syntax check (`isCorrect`) and an external link check.
- A magic link inside the value of an RFC template parameter (`rfc=RFC 2616`) is not reported, as legacy ignored RFCs found in template parameters; the RFC templates (`general_rfc_templates`) and `rfc_ignore_templates` settings decide which parameters count.
- A magic link inside the value of a template parameter listed in `general_magic_links_ignore_parameters` (lines `template|parameter`, positional parameters by their number, also when the magic link is nested in another template of that value) is not reported: MediaWiki makes no magic link when the template doesn't render the parameter as wikitext (an HTML anchor like `id` of `{{Ouvrage}}`, an external link text like `titre` of `{{Lien web}}`). Legacy had no such setting; it skipped most ISBNs at the start of a parameter value by a quirk of its syntax check.
- The replacements are never automatic, as in legacy: the suggested RFC templates (`general_rfc_templates`), then the interwiki links (`general_rfc_interwikis`).
- Not ported: the `category` parameter and the list of pages of the tracking category, and the action to view the RFC.
- These differences may appear in the bot comparison.

## 531 – Reference inside reference

- Nested references are found by pairing the `<ref>` and `</ref>` tags like legacy (the innermost start tag with the next end tag), because the page analysis pairs a start tag with the first end tag only, as MediaWiki does; the reference tags inside `<nowiki>`, `<pre>` and other tags without wiki content are ignored, a `<nowiki>` without end tag is not considered as opening such an area.
- The areas reported are the nested reference tags (from their start tag to their end tag, or the whole self-closing tag) and the prohibited templates found inside a reference.
- The prohibited templates are read from the `templates` parameter, completed by the template groups named in the `groups` parameter (in the legacy parameter, group names are prefixed by `+`); the group definitions come from the `template_groups` general parameter of the wiki.
- New `templates_with_parameter` parameter, not in legacy: a prohibited template listed in it is reported only when it has at least one parameter; the other prohibited templates are reported even without parameter, like legacy.
- These differences may appear in the bot comparison.

## 532 – Missing end tag

- Tags are paired by the page analysis (the last start tag with the next end tag of the same name); every start tag of the checked types (`abbr`, `b`, `big`, `blockquote`, `center`, `code`, `div`, `em`, `font`, `h1` to `h9`, `i`, `li`, `ol`, `p`, `s`, `small`, `span`, `strike`, `strong`, `sub`, `sup`, `table`, `td`, `tr`, `tt`, `u`, `ul`) left without end tag is reported, outside comments, `<nowiki>`, `<pre>`, `<score>` and other tags without wiki content.
- The replacements come from the same contexts as legacy, tried in the same order: tag with only an `id` attribute, link text, image description, table cell, list item, title, template parameter, then two identical tags in a row; the area is then reduced (spaces, comments, surrounding tags and surrounding bold or italic) and the end tag is added at the end of the area, automatically only when the area is balanced for bold and italic, does not contain the same tag nor the text of its name, and has some content.
- Not ported: the contexts of gallery image descriptions, HTML lists, tags inside other tags and last line of the text (the tags are still reported, without those replacements), the `<center>` closed rather than deleted in a table cell when error 541 is active, the safe-text check of the attributes of the start of a table, and the check that a tag may be left open.
- The legacy test of an area that must not be crossed by an element (`areInSameArea`) is replaced by a check that no template, parameter, function, link, image, table, table cell or complete tag is partly inside the area.
- A previous tag of the same name closed by the end tag of a tag at the end of its area must itself have no end tag; legacy count of apostrophes that could loop on some texts is fixed.
- Not ported: the global fix of legacy.
- `<tt>` is now a known HTML tag of the page analysis.
- These differences may appear in the bot comparison.

## 533 – Multi colon escape

- A link is reported when its target starts with a colon after the escaping colon (`[[::Test]]`), as found by the page analysis in links outside comments, `<nowiki>` and other non-wiki areas; links to namespaces (`[[::File:A.png]]`) are reported too.
- The replacement is automatic and keeps only one colon, removing the spaces before the extra colons and all the extra colons, as in legacy.
- Not ported: the list of pages of the Linter category `multi-colon-escape`, available in the Linter lists.
- These differences may appear in the bot comparison.

## 534 – Bogus image options

- Image options come from the page analysis: an `upright` value that is not numeric, which the analysis reads as a description, is recognized again from the prefix of the `upright` aliases of the wiki.
- Option names are case-sensitive as in MediaWiki; legacy reported `Thumb` like other mistakes.
- The error range includes the pipe before the option, so a removal deletes the pipe too, and a replacement starts with a pipe.
- `border` is independent of the frame formats (`thumb`, `frame`, `frameless`), while legacy considered `thumb|border` as two formats.
- A description kept (the last one) is shown as a related area, as there is no warning or correct level.
- The check of unsafe content for automatic replacements is simplified: an image containing `{{`, `{|` or a tag such as `ref`, `math` or `nowiki` is not corrected automatically.
- Not ported: the list of pages of the Linter category `bogus-image-options`.
- These differences may appear in the bot comparison.

## 535 – Tidy bug affecting font tags wrapping links

- The font tag must have a `color` attribute, and the replacement is automatic only when `color` is its only attribute, as in legacy.
- The link wrapped by the font tag must be an internal link, an interwiki link or an external link between square brackets; the replacement puts the font tags around the displayed text of the link.
- An external link without text (a numbered link such as `[https://example.org]`) is reported without replacement, as moving the font tags into the link would change its display.
- Not ported: the list of pages of the Linter category `tidy-font-bug`.
- These differences may appear in the bot comparison.

## 536 – Tidy whitespace bug

- As in legacy, a `span` whose content ends with spaces is reported when it is immediately followed by a `span` or `a` tag (opening or closing), and the replacement, never automatic, moves the spaces after the closing tag.
- Spans and tags come from the page analysis: those in comments, `<nowiki>` and other non-wiki areas are not considered.
- MediaWiki no longer uses Tidy (the `tidy-whitespace-bug` Linter category has been removed): the error is only useful for wikis still having it in their Check Wiki configuration.
- Not ported: the list of pages of the Linter category `tidy-whitespace-bug`.
- These differences may appear in the bot comparison.

## 537 – Unclosed quotes in heading

- Quotes are read as MediaWiki reads them: a heading is reported when a bold or italic is not closed at the end of
  its line. Legacy counted the groups of quotes, so it reported headings like `== l'''a'' ==` (an apostrophe then an
  italic), quotes in comments or `nowiki`, and didn't report unclosed bold and italic (`'''''a`).
- Legacy reported twice a heading with a single group of quotes, once without suggestions. It is reported once.
- Bold or italic not closed in a template parameter or a reference inside a heading is reported without suggestions.
- The quotes are closed with the markup of their type (`''a` → `''a''`), no suggestion with `...` in place of the text.
- Not ported: the list of pages of the Linter category `unclosed-quotes-in-heading`.

## 538 – Whitespace characters after heading

- As in legacy, the spaces and tabs at the end of the line of a heading are reported and removed automatically, including after a comment (`== A == <!-- a --> `); spaces between the heading and a comment are not reported.
- The end of a heading is found as MediaWiki finds it: a heading followed by a behavior switch (`== A == __NOTOC__ `) or a comment spanning several lines is also checked, and legacy didn't recognize as headings lines such as `== A == __NOTOC__`.
- Lines looking like headings in `nowiki` and other non-wiki areas are not considered.
- These differences may appear in the bot comparison.

## 539 – Misnested tags

- Tags crossing each other are detected for all HTML tags (legacy only checked `big`, `center`, `div`, `font`, `s`, `small`, `span`, `sub`, `sup` and `u`). The tags are swapped automatically in the same cases as legacy.
- Tags crossing a link are detected in both directions and in image captions. The closing tag is moved into the text of the link automatically only when the tag starts inside the link and closes right after it.
- `b`, `big`, `code`, `em`, `font`, `i`, `s`, `small`, `strike`, `strong`, `tt` and `u` are reported when they start and end in different blocks (paragraph, preformatted block, list item, or text in no block), or when a list starts inside them. `span`, `sub` and `sup` are reported only when they end after the list item or paragraph where they start, or when a list starts inside them. The closing tag is moved automatically only when nothing but line breaks separates it from the end of the text of the block.
- Bold and italic are read as MediaWiki reads them: any formatting crossing a tag or a link is reported, without suggestions when the quotes can't be moved safely (legacy only handled quotes at the beginning or the end of the tag or link). Moving quotes is automatic only when the moved part has no other apostrophe and the lines have no other bold or italic.
- Quotes are not moved outside `blockquote`, `center`, `div` and `p`, as they can't contain a block.
- Bold and italic crossing each other (`l'''X'' et l'''Y''`) are reported without suggestion, from the opening of the second one to the end of the first one. They are not reported when one of them starts and ends in different parameters of an image (`alt=l'''X'' a|l'''X'' a`).
- A tag opened in the last cell of a table and closed just after the end of the table is reported, with a manual suggestion to close it before the end of the table. With other text before the closing tag, or a tag opened elsewhere in the table, the Linter category is `missing-end-tag` or `stripped-tag`: not reported.
- The first line of a table cell is in no paragraph for MediaWiki, the following lines are: a tag (except `span`, `sub` and `sup`) opened in the first line and closed in a following one is reported. Line breaks inside a link are ignored.
- The same tags are reported when they mix a block (`div`, `center`, `gallery`, `references`, thumbnail…) with text, as MediaWiki adds a paragraph around the text. They are not reported in another tag, a list item, a table cell, a link or a title, where no paragraph is added.
- Blocks produced by templates are not detected, and paragraphs are not analyzed in template parameters: the Linter lists more pages.
- Not ported: the list of pages of the Linter category `misnested-tag`.
- These differences may appear in the bot comparison.

## 540 – Missing end bold/italic

- Bold and italic are read as MediaWiki reads them, line by line: only quotes left open at the end of their line are reported. Bold or italic crossing a link or a tag is reported by error 539.
- Quotes followed by nothing are removed, automatically except after a digit, in unnamed template parameters, in link texts, references or other tags left empty, or when the area holds other quotes or apostrophes.
- The quotes are closed with the markup of their type (`''a` → `''a''`). Closing is automatic in headings, table cells and captions, link texts, image captions and named template parameters, and in list items and tags only for plain text; never in other lines and unnamed template parameters, where a manual suggestion is offered.
- Quotes followed by a link or a template are closed after it, automatically only for a link that ends the area (punctuation aside) or is between parentheses.
- Quotes in the options of table cells and in areas not read as wiki text are not detected.
- Not ported: the replacement of the text inside references by a space, the special handling of redirects and the list of pages of the Linter category `missing-end-tag`.
- Headings with unclosed quotes are also reported by error 537.
- These differences may appear in the bot comparison.

## 541 – Obsolete tag

- `size` is converted to the matching CSS keyword (`size="3"` → `font-size: medium`) instead of an invalid CSS value; `color="ff0000"` gets its `#`.
- Attributes of `<font>` that can not be converted are kept on the `<span>`, and the converted declarations are added before the existing `style`, which is kept whole. Such replacements are not automatic, except when only `style` is kept.
- A `<font>` is not converted automatically when its content has several lines, is in a table cell (a manual suggestion is offered, legacy WPCleaner offers none) or has a value that can not be checked; a `<font>` without any attribute is removed.
- The attributes of `<center>`, `<strike>` and `<tt>` are kept on the tags replacing them.
- A table cell is centered only when it has no `align` attribute and no `text-align` style.
- Self-closing and unpaired tags are reported without suggestion.
- A configured `center_templates` template is used automatically only if the tag has no attribute and its content no pipe outside links and templates.
- `<big>` is not reported, like legacy WPCleaner, although the Linter category `obsolete-tag` includes it; the pages of this category are not listed.
- These differences may appear in the bot comparison.

## 542 – Empty ref tag

- References containing only line breaks or tabs are empty too (legacy: only spaces).
- The separation with the next or previous reference is removed only when it holds no punctuation and at most one line break (legacy removed the punctuation before the next reference, and paragraph breaks).
- An empty reference following other references is removed alone or with the separation before it: legacy removed everything since the end of the first reference of the group, including the references in between.
- These differences may appear in the bot comparison.

## 543 – Pipe in external link

- Only bracketed links are checked (legacy also checked free links).
- A pipe in the URL is reported whatever follows it: legacy missed the most common form, `[URL|Title]`.
- A pipe starting the link text (`[URL |Title]`) is reported too.
- Pipes inside templates, parser functions, parameters and comments placed in the link are ignored.
- The pipe is replaced automatically only when it is clearly a separator (followed by a space, by the end of the URL or by the end of the link), and only in the main namespace. Otherwise, replacing the pipe and encoding it as `%7C` are both suggested.
- Several pipes following each other are replaced together.
- These differences may appear in the bot comparison.

## 544 – Missing end template in a pair

- An opening template starting a `<center>` tag is reported once, from the template to the end of the tag, with the closing template suggested before `</center>` (legacy reported the template without suggestion, and `</center>` as a second error).
- A template that both opens and closes a pair closes the previous one (legacy: it closed itself).
- Template names are compared as titles, so a namespace prefix (`{{Modèle:Début colonnes}}`) is recognized too.
- In the YAML configuration, `pair_templates` is a list of `template` and `closing_templates`; the first closing template is the one suggested, like legacy.

## 545 – Template with deprecated parameter

- A parameter followed by other unnamed parameters is reported without any replacement when it is unnamed itself: renaming, deleting or commenting it would shift the numbering of the following ones (legacy offered them as manual replacements).
- A parameter is not renamed automatically when another parameter of the template has the new name or would also be renamed to it (legacy could rename `accessdate` and `access-date` to the same name, creating a duplicate argument).
- An empty parameter defined twice is not deleted automatically.
- A parameter whose name is split by a comment is not renamed.
- An empty parameter is not offered to be commented out.
- The list of pages of the `categories` parameter is not ported.
- In the YAML configuration, `templates`, `replace_parameters` and `replace_values` are lists of mappings with `template` or `group` and `parameters`, plus `explanation`, `new_name`, or `value`, `new_name` and `new_value`; parameter names can't contain commas.
- These differences may appear in the bot comparison.

## 546 – Article without categories

- The error is located on the last non-blank line of the page (legacy reported it without location).
- Template names are compared as titles, so a namespace prefix (`{{Modèle:Homonymie}}`) is recognized too.
- In the YAML configuration, `templates` is a list of `template`, `parameters` and `values`: the template categorizes the page when one of the parameters is present with one of the values (`parameters` alone: present; `values` needed with `*`).
- These differences may appear in the bot comparison.

## 547 – Empty list item

- An item of a parser function is not removed automatically, like an item of a template or an image.
- An item holding only no-break spaces is empty, as in legacy, but not an item holding `&nbsp;`.
- Template names are compared as titles, so a namespace prefix (`{{Modèle:Vers}}`) is recognized too.
- In the YAML configuration, `templates` is a list of `template` and optional `parameters`: without `parameters`, the whole template is ignored.
- These differences may appear in the bot comparison.

## 548 – Punctuation in link

- A link whose text is punctuation preceded by spaces (`[[a| ,]]`) is replaced by its whole text, legacy moved it out and left a link with a blank text.
- Text made of punctuation with spaces is never removed automatically, legacy did it when the previous link had the same target.
- Punctuation is not moved automatically after an internal or interwiki link followed by its link trail (`[[a|b,]]s`).
- Ignored links are compared as titles, and an entry with a section (`Bracket#Parentheses`) ignores only the links to this section, legacy never matched it.
- These differences may appear in the bot comparison.

## 549 – Split link

- Links are compared by the title they lead to and their section, so links differing only by the first letter case or underscores (`[[paris|a]][[Paris|b]]`) are reported too.
- The suggestion grouping the links is not offered when they have no text left (legacy suggested `[[a|]]`).
- The suggestions keeping only one text keep its surrounding spaces.
- Suggestions giving the same text are offered once.
- These differences may appear in the bot comparison.

## 550 – Link without text

- Ignored links are compared as titles, so the first letter case or underscores don't matter, and an entry with a section (`Bracket#Parentheses`) ignores only the links to this section.
- Automatic fixes are limited to the main namespace, errors are reported in all namespaces.
- A space is not suggested twice when a typographic space is already suggested, automatically.
- These differences may appear in the bot comparison.

## 551 – Empty line

- A `nowiki` pair with a visible content (`<nowiki>''</nowiki>`, displayed as two apostrophes) is not reported.
- These differences may appear in the bot comparison.

## 552 – Template ending with }}}

- Braces that may close something else are recognized only when two closing braces follow and an unclosed `{{` precedes the template, so an enclosing template whose name contains braces or a `{{{` parameter are not reported (legacy only looked at the enclosing templates and functions).
- Comments and `nowiki` contents are ignored when looking for this unclosed `{{`.
- Parser functions and variables get the same suggestions as templates (legacy only suggested removing the brace).
- `ignore_templates` compares titles, so the first letter case or underscores don't matter, and also applies to variables such as `{{!}}`.
- `{{!}}}` is not reported as a table end even when spaces precede it on its line.
- No automatic fix, as in legacy.
- These differences may appear in the bot comparison.

## 553 – nowiki tag after internal link

- An empty `<nowiki></nowiki>` pair is reported like `<nowiki/>`, legacy only reported the self-closing tag.
- The error ends with the letters following the tag, legacy also took the next character, and its suggestions separating or shortening the link then removed it.
- Accents are ignored by removing diacritics when comparing a link text with its target, legacy used a per-wiki list of characters.
- Redirects aren't followed when deciding if the new text can be linked automatically.
- A link inside an external link without closing bracket gets no special treatment for automatic fixes.
- Suggestions giving the same text are offered once.
- These differences may appear in the bot comparison.

## 555 – nowiki tag in text

- A tag preceded in its template or parser function parameter only by whitespace is not reported, legacy only skipped a template parameter with at most one character before the tag.
- The error covers the tag and the letters around it, legacy also took the neighbouring characters.
- A tag before an external link is replaced by its content followed by a space, legacy put the space before the content.
- Automatic fixes are also refused when the text moved at the beginning of a line would start with `:` or `;`, when the tag is alone on its line, and when `//` is next to the tag (removing it could create a link).
- These differences may appear in the bot comparison.
