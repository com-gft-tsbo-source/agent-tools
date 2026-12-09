---
id: T-01M906QVMN3E91PEKN7VJJEEYH
handle: T-0095
type: task
title: Record a Research Note's sources after create
status: done
revision: 9
created: 2026-12-04T09:39:05.013681300Z
updated: 2026-12-09T13:30:20.473701900Z
author: agent:meta
refs:
  - id: T-01M906QR8ZMQTXJ3PT8N0MNB1C
    rel: depends-on
    handle: T-0094
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGMFDSE91HB1QH1WZV
    rel: input
    handle: TICKET-0102
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGQ5GRX99VKD9YCDSX
    rel: input
    handle: TICKET-0101
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0102-*.md
  - name: note
    glob: roadmap/ticket/TICKET-0101-*.md
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: types/research-note.schema.json
  - path: types/research-note.body.md
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/Schema.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/SchemaTrees.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/SchemaValidation.java
  - path: plugins/core/skills/research/SKILL.md
  - path: plugins/core/skills/research/ADAPTATIONS.md
  - path: patches/research.patch
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/domain/contract/SchemaValidationTest.java
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/ResearchNoteCliTest.java
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/ItemCliTest.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Build [Sources after create](roadmap/ticket/TICKET-0102-sources-after-create.md) (input `ticket`) as resolved: a research subagent creates its Research Note before it knows a source and records each source as it finds it. It amends [Detailing the Research Note](roadmap/ticket/TICKET-0101-detailing-the-research-note.md) (input `note`) items 3 to 5. Settled in the Preflight with the human on 2026-12-04:

1. **`x-required-from`** in `common` (`Schema`, `SchemaTrees`, `SchemaValidation`): "from `<status>` on" follows the order of the values in the type's `status` enum (`draft` < `review` < `approved` < `superseded` for `lifecycle-status`); a status not in the enum counts as before. `submit` checks the Document against its target status (`review`). A schema whose `x-required-from` names a status outside its `status` enum is refused when the type is loaded, like other schema errors. `types/research-note.schema.json` marks `sources` with `x-required-from: review`.
2. **Contract** (`tools/doc/src/main/resources/openapi.yaml`): two operations, `item.add` as `POST /documents/{document}/items/{field}` and `item.replace` as `PUT /documents/{document}/items/{field}/{number}`, the item itself as the whole request body, `--revision` required. CLI: `at-doc item add <Handle> <field> --body @item.json --revision <r>` and `at-doc item replace <Handle> <field> <number> --body @item.json --revision <r>`, positional field and number in place of the ticket's `--field`/`--number`. Output `{handle, id, type, title, status, revision, path, field, number}`. The exit codes and refusals are those of TICKET-0102 item 2. Help texts cite no tickets.
3. **`## Sources` generated** for `research-note` as TICKET-0102 item 4 says, on every write (`create`, `revise`, `item`, `submit`); the skeleton `types/research-note.body.md` loses the HTML comment of that section.
4. **The `research` skill** as TICKET-0102 item 5 says: `SKILL.md`, `ADAPTATIONS.md`, the patch regenerated with `scripts/skills/refresh.sh` and checked with `scripts/skills/check.sh`.
5. **Tests**, test-first:
   - `SchemaValidationTest`: `x-required-from` skipped before the status and applied at and after it; item rules still checked in a draft; a status outside the enum refused.
   - `ResearchNoteCliTest`: `create` with `question` alone works and yields an empty `## Sources`; `lint` clean on that draft; `submit` without sources refused with exit 5 and nothing written; `item add` twice prints numbers 1 and 2 and regenerates `## Sources` with a url line and a path line; `item replace` of number 1 keeps the number and rewrites its line; `revise` after a hand edit of `## Sources` puts the generated list back; a missing `## Sources` heading is appended; `submit` with sources succeeds. Adjust the existing tests that expect `create` to refuse an empty or missing `sources`.
   - New `ItemCliTest` in `tools/doc`, on any at-doc type: number out of range, a field that is not an array of the type's own fields (e.g. `refs`), a stale revision (exit 4), a frozen Document, an item breaking the item schema, each with nothing written; a pending hand edit folded in; `--format md` of `item add` and `item replace`.
6. **Docs**: no new term in `CONTEXT.md`; `docs/agents` and the READMEs stay unchanged.

## History

- 2026-12-04T09:39:04.957743100Z r1 agent:meta create content — created
- 2026-12-04T22:51:19.750728780Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-04T22:53:28.596322565Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-04T22:53:34.113477905Z agent:coder log lifecycle — Preflight: TICKET-0102 decided with the human first (two rounds) and resolved
- 2026-12-04T22:53:36.488840579Z agent:coder log lifecycle — Preflight: x-required-from follows the status enum order; submit checks against its target status; unknown status refused at type load
- 2026-12-04T22:53:38.818047025Z agent:coder log lifecycle — Preflight: item.add/item.replace as two operations, field and number positional, item as the whole body
- 2026-12-04T22:53:41.161578683Z agent:coder log lifecycle — Preflight: outputs extended to schema, skeleton, common validator, research skill and patch, tests; tests and docs settled
- 2026-12-04T22:53:44.627438978Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: TICKET-0102 decided and resolved first; the Task now pins x-required-from semantics, the item contract shape, the outputs and the tests.; waiting for approval
- 2026-12-04T22:54:49.902993989Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T22:54:57.610876384Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T23:05:59.892743180Z agent:coder log lifecycle — common: x-required-from in Schema/SchemaTrees/SchemaValidation, checked at type load in TypeRegistry (plus isCommonField); StorePolicy gains a body hook applied by DocumentStore on every write
- 2026-12-04T23:06:02.252759846Z agent:coder log lifecycle — at-doc: item.add/item.replace (usecase Items), SourcesSection generating ## Sources via DocumentPolicy; research-note schema and skeleton updated
- 2026-12-04T23:06:04.575454981Z agent:coder log lifecycle — research skill steps rewritten, ADAPTATIONS.md entry, patches/research.patch regenerated; mvn verify green
- 2026-12-04T23:06:06.870503881Z agent:coder log lifecycle — Deviation: the contract checks require an object or array request body, so item works on lists of objects only; a list of scalars is refused (exit 5)
- 2026-12-04T23:06:15.869335253Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Built TICKET-0102: x-required-from in common's validator, at-doc item add|replace, a generated ## Sources for research-note and the research skill's new flow; reviewers should look at the new StorePolicy body hook in DocumentStore.prepared, the restriction of item to lists of objects (the contract checks require an object body), the 4-arg Schema/StorePolicy overloads kept for compatibility, and that scripts/skills/check.sh already reports domain-modeling, prototype and setup patches stale on this Linux machine on a clean main.; waiting for review
- 2026-12-04T23:07:27.969580532Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0093
- 2026-12-09T13:30:20.473701900Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
