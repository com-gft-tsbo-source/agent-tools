---
id: TICKET-01M8EGSPYGQ5GRX99VKD9YCDSX
handle: TICKET-0101
type: ticket
title: Detailing the Research Note
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: depends-on
    handle: TICKET-0076
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: amends
    handle: TICKET-0076
kind: grilling
gist: 'T-0042: `research-note` (`NOTE-`) with a one-line `question` and at least one
  closed source (`title`, `accessed` as a date, `url` or `path`), enforced by `common`''s
  validator, which learns `minItems` and `anyOf`; created after the research with
  its sources in `--body` `fields`; a body skeleton with numbered citations and optional
  `confidence` per claim; the `research` skill writes as `agent:researcher`, refs
  its ticket when given one and stops without a Workspace.'
resolved: 2026-11-27T12:48:31.627411800Z
---
# Detailing the Research Note

## Question

Detailing T-0042, which adds the Document Type `research-note` and adapts the `research` skill as [Detailing P2b](TICKET-0076-detailing-p2b.md) items 4 to 6 decide. The code leaves some of it open: the frontmatter validator ignores `minItems`, `anyOf` and `format`, so "at least one source, each with `url` or `path`" is not enforced by a schema today; `sources` is a list, so `create` takes it only through `--body` `fields`; body skeletons fill in `{{.title}}` alone; lint checks no body sections. Open as well: when the research subagent creates the Note, the `question` field against the body's `## Question`, how claims cite their sources, whether the ticket ref is required, what the skill does outside a Workspace, the subagent's author, the skill's metadata, the outputs and the tests.

## Resolution

Grilled with the human on 2026-11-26. Details [Detailing P2b](TICKET-0076-detailing-p2b.md) items 4 and 6. No new term, no ADR. Two points raised in the session are recorded as open tickets: [Sources after create](TICKET-0102-sources-after-create.md) and [A skill for Agents using the Tools](TICKET-0103-a-skill-for-agents-using-the-tools.md).

1. **Schema** `types/research-note.schema.json`: `x-prefix: NOTE`, `x-owner: at-doc`, `status` from `$defs/lifecycle-status`. `question`: a string, the question in one line, required. `sources`: an array, required, `minItems: 1`; each item a closed object (`additionalProperties: false`) with `title` (required), `accessed` (required, `format: date`, the format unchecked like every `format` today), `url` and `path` (relative to the Workspace root, like Evidence Anchors), at least one of the two through `anyOf: [{required: [url]}, {required: [path]}]`. No x-rels of its own; a `derives-from` ref to a ticket is optional and resolves through `at-roadmap resolve` ([ADR 0007](../../docs/adr/ADR-0007-one-handle-namespace-refs-resolved-acros.md)). The Notes live in `docs/research-note/`.
2. **The validator learns `minItems` and `anyOf`**: `common`'s `Schema`, `SchemaTrees` and `SchemaValidation` keep and enforce both, at any depth, for type schemas and contracts alike. So `create` and `revise` refuse a Note without a source, or a source without `url` and `path`, with exit 5, and `validate` and `lint` report it. Other keywords stay ignored.
3. **Sources at create**: the subagent creates the Note after its research, with all its sources in `--body` `fields`; a source found later goes into the frontmatter by hand, then `revise`. Creating first and adding sources through commands of their own is [Sources after create](TICKET-0102-sources-after-create.md).
4. **Body skeleton** `types/research-note.body.md`: `# {{.title}}`, then `## Question` (the question with its context: why it is asked, its scope, what is out of scope; the `question` field holds it in one line), `## Findings` (one bullet per claim, ending with the numbers of its sources, `[1]`, `[2]`, and optionally `(confidence: observed|inferred|hypothesis)`, the values of `$defs/confidence`), `## Sources` (a numbered list in the order of the `sources` field). HTML comments in the skeleton explain the conventions, as in the ADR skeleton; lint gets no new body rule.
5. **The adapted `research` skill**: the background subagent sets `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher`, researches against primary sources, then runs `at-doc create --type research-note` with `question` and `sources`, and `--ref derives-from=<TICKET-Handle>` when it was given a ticket (wayfinder gives one; on its own the skill runs without); it fills the body, runs `at-doc revise` and `at-doc submit`, and reports the Handle. Approving is the human's, with the ticket's Resolution (076 item 6). Without a Workspace, or without `at-doc` on the `PATH` or in `dist/bin` (076 item 7), it says so and stops; there is no fallback to a loose Markdown file. The `description` in `SKILL.md` names the Research Note instead of "a Markdown file in the repo"; `agents/openai.yaml` stays unchanged. Codebase-agnostic. `ADAPTATIONS.md` records each change; the patch is regenerated with `scripts/skills/refresh.sh` and checked with `scripts/skills/check.sh`.
6. **README**: `architecture/README.md` has no list of Document Types; its layout gets `docs/research-note/` beside `docs/adr/`. The root `research/` line stays: it holds planning notes from before the Research Note.
7. **Outputs of T-0042**: the schema, the body skeleton, `SKILL.md`, `ADAPTATIONS.md` and `patches/research.patch` of the skill, `Schema.java`, `SchemaTrees.java` and `SchemaValidation.java` in `common`, the new test class `ResearchNoteCliTest` in `tools/doc`, `BuiltInTypesTest` and `architecture/README.md`.
8. **Tests**: unit tests of `minItems` and `anyOf` in `common` (an empty and a short array, nested items, no branch matching, one matching). `ResearchNoteCliTest` through `CliHarness` in a scratch Workspace: a ticket created with a second `CliHarness(new RoadmapModule(), ws, home)` on the same Workspace (as in `ImportCliTest` of `wayfinder`); `at-doc create --type research-note` with `fields` in `--body` and `--ref derives-from=TICKET-0001`, the ref stored with the ticket's Document ID and Handle; the body skeleton; `lint` clean, `revise`, `submit`; refused with exit 5 and nothing written: no `sources`, an empty `sources`, a source with neither `url` nor `path`, a source without `title` or `accessed`, an unknown field in a source, no `question`; a ref to a missing ticket refused; `--format md` of `create` and `show`. `BuiltInTypesTest` lists the new type and its owner.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/101-detailing-the-research-note.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.627411800Z r1 agent:author — imported
