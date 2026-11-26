---
id: T-01M841PRV76E198FT81T5VRXS1
handle: T-0042
type: task
title: Add the Research Note and adapt the research skill
status: done
revision: 5
created: 2026-11-23T11:12:22.391607500Z
updated: 2026-11-26T13:44:53.011923400Z
author: agent:meta
refs:
  - id: T-01M841PGGT8Z59MJFQ5BKDBQ2G
    rel: depends-on
    handle: T-0038
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: detail
    glob: architecture/roadmap/tickets/101-detailing-the-research-note.md
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: types
    glob: architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: doc-steps
    glob: architecture/CLAUDE.md
  - name: references
    id: ADR-0007
outputs:
  - path: types/research-note.schema.json
  - path: types/research-note.body.md
  - path: plugins/core/skills/research/SKILL.md
  - path: plugins/core/skills/research/ADAPTATIONS.md
  - path: patches/research.patch
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/Schema.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/SchemaTrees.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/SchemaValidation.java
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/ResearchNoteCliTest.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/usecase/BuiltInTypesTest.java
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Add the built-in Document Type `research-note` and make the `research` skill write one, as [Detailing the Research Note](architecture/roadmap/tickets/101-detailing-the-research-note.md) decides (input `detail`, which details [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) items 4 to 6, input `decision`). Where they differ, `detail` wins.

**1. The validator learns `minItems` and `anyOf`** (detail item 2). Build on `common`'s `Schema`, `SchemaTrees` and `SchemaValidation` (`tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/`): keep both keywords when a schema tree is read and enforce them at any depth, for type schemas and contracts alike; `$ref`s inside an `anyOf` branch resolve as elsewhere. A violation names the path and the rule, like the existing ones. Other unsupported keywords stay ignored. Unit tests first: an empty and a too-short array, `minItems` on nested items, an object matching no `anyOf` branch, one matching one branch, one matching both.

**2. The type** (detail items 1 and 4):

- `types/research-note.schema.json`: `x-prefix: NOTE`, `x-owner: at-doc`, a `description`, `status` from `$defs/lifecycle-status`; `question` (string, the question in one line) and `sources` (array, `minItems: 1`; each item an object with `additionalProperties: false`, `title` and `accessed` required, `accessed` with `format: date`, `url` and `path` (relative to the Workspace root) as strings, `anyOf: [{required: [url]}, {required: [path]}]`), both required. No `x-rels`: the `derives-from` ref to a ticket is optional and resolves through `at-roadmap resolve` (ADR-0007) without any change to it.
- `types/research-note.body.md`: the title as H1 (the placeholder as in `types/adr.body.md`), then `## Question` (context, why it is asked, scope, what is out of scope; the field holds it in one line), `## Findings` (one bullet per claim ending with its source numbers `[1]`, `[2]` and optionally `(confidence: observed|inferred|hypothesis)`, the values of `$defs/confidence`), `## Sources` (a numbered list in the order of the `sources` field). HTML comments explain the conventions, as in the ADR skeleton. No lint rule on the body.
- The type is picked up from `types/` by itself; `BuiltInTypesTest` lists the new type and its owner `at-doc` (and its count in the method name).

**3. `ResearchNoteCliTest`** in `tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/`, end to end through `CliHarness` in a scratch Workspace; model on `DocCliTest.Create` (`--body @file` with `fields`), `ReferencesCliTest` and `LifecycleCliTest`. A ticket is created with a second `CliHarness(new RoadmapModule(), ws, home)` on the same Workspace, as `ImportCliTest` in `tools/wayfinder` does (`roadmap` is already a test dependency of `doc`; fixtures in `RoadmapFixture`). Cases: `at-doc create --type research-note` with `question` and `sources` in `fields` and `--ref derives-from=TICKET-0001`, the file in `docs/research-note/` with the body skeleton and the ref stored with the ticket's Document ID and Handle; `lint` clean; a body edit, `revise`, `submit` (draft to review); refused with exit 5 and nothing written: no `sources`, an empty `sources`, a source with neither `url` nor `path`, a source without `title`, one without `accessed`, an unknown field in a source, no `question`; `revise` refusing a hand edit that empties `sources`; a ref to a missing ticket refused; the `--format md` output of `create` and `show`.

**4. The `research` skill** (detail item 5), in `plugins/core/skills/research/`: `SKILL.md` keeps upstream's shape. The background subagent sets `AGENT_TOOLS_COMMON_AUTHOR=agent:researcher`; step 1 stays; steps 2 and 3 become: after the research, `at-doc create --type research-note --title ... --body @<file>` with `question` and `sources` in `fields`, plus `--ref derives-from=<TICKET-Handle>` when it was given a ticket; fill the body in the file along the skeleton; `at-doc revise <Handle> --revision n`; `at-doc submit <Handle> --revision n`; report the Handle. Approval is the human's. Without a Workspace, or without `at-doc` on the `PATH` or in `dist/bin`, it says so and stops; no fallback to a Markdown file. The `description` names the Research Note instead of a Markdown file in the repo; `agents/openai.yaml` stays unchanged. Keep the steps short; a later skill for Agents using the Tools (open ticket 103) will replace them with a pointer. Codebase-agnostic. Record each change and its reason in `ADAPTATIONS.md`, regenerate `patches/research.patch` with `scripts/skills/refresh.sh`, and check with `scripts/skills/check.sh` (CLAUDE.md, 'Adapted upstream skills', and the Bash gotcha on `TMPDIR`); commit through the Bash tool so the pre-commit hook runs.

**5. README**: in the layout of `architecture/README.md`, add `docs/research-note/` (Research Notes, `NOTE-NNNN-slug.md`, written through `at-doc`) beside `docs/adr/`; the root `research/` line stays. `architecture/README.md` has no list of Document Types to extend.

Not in scope: an empty `sources` in a draft and commands to edit sources (open ticket 102).

## History

- 2026-11-23T11:12:22.371828200Z agent:meta — created
- 2026-11-26T13:29:01.420035800Z r2 agent:meta — updated description, inputs, outputs
- 2026-11-26T13:33:11.874663700Z r3 agent:coder [open → in-progress] — started
- 2026-11-26T13:35:45.018282000Z agent:coder — Validator learns minItems and anyOf (SchemaValidationTest); type research-note with schema and skeleton; ResearchNoteCliTest and BuiltInTypesTest green
- 2026-11-26T13:39:08.081314100Z agent:coder — research skill adapted (SKILL.md, ADAPTATIONS.md, patch regenerated, check.sh clean); README layout line; mvn verify green; md output of create, show and schema checked in a scratch Workspace with the skill's steps
- 2026-11-26T13:39:11.463540100Z r4 agent:coder [in-progress → in-review] — finished: Added the research-note type (NOTE-) with minItems and anyOf enforced by common's validator, its CLI tests, and the research skill writing a Research Note through at-doc; beyond the outputs, look at SchemaValidationTest (new MinItems and AnyOf cases), the anyOf message wording, and that contracts now enforce both keywords too.; waiting for review
- 2026-11-26T13:44:53.010924800Z r5 human:tsbo [in-review → done] — approved in REVIEW-0054
