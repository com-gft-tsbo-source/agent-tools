---
id: TICKET-01M8EGSPYGMFDSE91HB1QH1WZV
handle: TICKET-0102
type: ticket
title: Sources after create
status: resolved
revision: 3
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-12-04T22:51:05.079135547Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGQ5GRX99VKD9YCDSX
    rel: depends-on
    handle: TICKET-0101
  - id: TICKET-01M8EGSPYGQ5GRX99VKD9YCDSX
    rel: amends
    handle: TICKET-0101
kind: grilling
gist: 'Sources after create: x-required-from <status> lets a draft Note lack sources
  until submit; at-doc item add|replace edits one item of an array field by 1-based
  number; no remove; ## Sources generated from the field; the research skill records
  sources as it finds them.'
resolved: 2026-12-04T22:51:05.070644166Z
---
# Sources after create

## Question

Raised by the human while detailing T-0042 ([Detailing the Research Note](TICKET-0101-detailing-the-research-note.md) item 3): a research subagent should be able to create its Research Note before it knows a source, and record sources as it finds them. P2b refuses a Note without a source at `create` (`minItems: 1`), and a later source is added to the frontmatter by hand.

To settle:
- Is an empty `sources` allowed in a draft and refused only by `lint` and `submit`? Is that a rule of `research-note` alone, or a general mechanism (fields required from a status on)?
- Which commands add, remove and replace a source (`at-doc source add|remove|replace <Handle>`, or a generic list-field edit)? How is a source addressed (index, `url`/`path`)?
- How do the numbers in the body's `## Sources` and the claims' citations stay in step when a source is removed or replaced?

## Resolution

Grilled with the human on 2026-12-04 (two rounds, in the History), so that T-0095 can build it. Amends [Detailing the Research Note](TICKET-0101-detailing-the-research-note.md) items 3, 4 and 5. No new term, no ADR.

1. **Fields required from a status on**: a type schema may mark a property with `x-required-from: <status>`; `common`'s validator learns the keyword. Before that status the property's `required` and `minItems` are not applied: `create`, `revise`, `validate` and `lint` accept a draft without it or with it empty. From that status on both apply: `submit` refuses (exit 5) and `lint` reports an error. The rules of the items that exist always apply. `research-note` marks `sources` with `x-required-from: review`.
2. **`at-doc item add|replace`**: a generic edit of one item of an array field among the type's own fields, `at-doc item add <Handle> --field <f> --body @item.json --revision <r>` and `at-doc item replace <Handle> --field <f> --number <n> --body @item.json --revision <r>`. An item is addressed by its 1-based number, the one the body cites; `add` appends and prints the new number. The item is checked against the field's item schema; the write is revision + 1 as for `revise`, and pending hand edits are folded in. A stale revision exits 4. A frozen Document, one with an open successor, a field that is not an array of the type's own fields (Tool fields such as `refs` and `evidence` included) or a number out of range is refused with exit 5; a Task, Group, Set, Loop or Run with exit 2, naming the Executable that writes it. It covers every type `at-doc` writes; no `spec.` or `review.` variants for now.
3. **No remove**: a source that was consulted stays, so numbers never shift; `replace` keeps the number. A real removal is a hand edit, then `revise`.
4. **`## Sources` is generated** (a rule of `research-note` in `at-doc`'s code, not a schema mechanism): on every write the Tool replaces what lies between the body's `## Sources` heading and the next `##` heading or the end, or appends the heading when it is missing, with one line per source in the order of the field: `N. <title>, <url>, accessed <YYYY-MM-DD>`, a `path` in backticks, `url` first when a source has both; empty without sources. The skeleton loses its HTML comment for that section. The citations `[n]` in `## Findings` stay hand-written; the Tool never rewrites them.
5. **The `research` skill follows**, in T-0095: the subagent creates the Note as soon as it has the question (`question`, no `sources`), records each source with `at-doc item add` as it finds it and cites the printed number in `## Findings`, then runs `revise` and `submit`. `ADAPTATIONS.md` records the change; the patch is regenerated.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/102-sources-after-create.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.627411800Z r1 agent:author — imported
- 2026-12-04T22:42:35.620618604Z agent:griller log lifecycle — Round 1: Q1 Empty sources in a draft [decision] ��� yes: general property keyword x-required-from: <status>, research-note marks sources with review; before it required/minItems are skipped, from it submit refuses and lint errors; item rules still hold; Q2 Commands [decision] ��� yes: generic at-doc item add|replace <Handle> --field <f> (--number <n>) --body, item schema checked, revision+1, drafts only, Tool fields refused, 1-based numbers, add prints the number; Q3 Numbers in step [decision] ��� yes: no remove (hand edit + revise), ## Sources regenerated from the field on every write, citations never rewritten; amends TICKET-0101 items 3 and 4
- 2026-12-04T22:45:48.030220285Z agent:griller log lifecycle — Round 2: Q4 research skill follows [decision] ��� yes, in T-0095: create with question first, item add per source, cite printed number, revise, submit; amends TICKET-0101 items 3 and 5; Q5 Sources format [decision] ��� yes: 'N. <title>, <url>, accessed <date>', path in backticks, url first when both, section between ## Sources and next ## replaced or appended, empty without sources, its skeleton comment goes; Q6 item reach [decision] ��� yes: --revision (exit 4), folds hand edits, frozen/open successor/non-array/own-field-only/out of range exit 5, Executables exit 2, all at-doc types, no spec./review. variants; Q7 generated section [decision] ��� yes: research-note rule in at-doc code
- 2026-12-04T22:51:03.893625934Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T22:51:05.073067336Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
