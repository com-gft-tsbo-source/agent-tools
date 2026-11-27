---
id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
handle: TICKET-0019
type: ticket
title: Structured Findings
status: resolved
revision: 1
created: 2026-11-27T12:48:31.684018300Z
updated: 2026-11-27T12:48:31.684018300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY4ACMP9QQVJ64GYKDZ
    rel: depends-on
    handle: TICKET-0016
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: amends
    handle: TICKET-0012
kind: grilling
gist: required Finding Kind (`finding.kind-<name>.schema.json` registry, built-in
  `note`) with frontmatter `items` (`key` = Fact id or `x-key` pattern, `confidence`,
  evidence names, flat fields); violation at `finish` = Failed Run; grouping by (kind,
  key) and reserved `x-merge` fixed now, the merge operation in P7.
resolved: 2026-11-27T12:48:31.605967000Z
---
# Structured Findings

## Question

[Sets and iteration](TICKET-0012-sets-and-iteration.md) introduced the `finding` Document Type: one Instance Task's result, approved automatically, used only as input for reduce Tasks. Reduce is done by an Agent reading all Findings. With thousands of Findings, as in a large legacy codebase, Agent-only reduce loses information and cannot be checked. Should Findings carry structured, machine-readable fields, so that they can be merged deterministically and Agents only name and summarise?

- **Schema per template**: may a Prompt Template declare a schema for the frontmatter of its `finding` outputs (e.g. in its `outputs:` frontmatter, which `at-template lint` and `at-task create` already check)? Where does the schema live, and how does it relate to the built-in `finding` type schema and to [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md)?
- **Validation**: does `at-task finish` validate a Finding against that schema as part of its output checks, and is a violation a Failed Run?
- **Body vs fields**: which part stays prose, which part becomes fields (lists of items with evidence and confidence)?
- **Merging**: which Tool merges structured Findings later (e.g. an `at-doc` operation, or a Command Task with an external tool), and what must the format guarantee now so that merging needs no Agent? The merge operation itself may be decided later.

Affects P1 deliverable 5 (built-in `finding` schema) and the P3 analyst templates; P0 is unaffected.

## Resolution

> Amended by [Naming the Finding Kind's schema in Prompts](TICKET-0066-naming-the-finding-kind-s-schema-in-prom.md): Agents check a Finding before `finish` with `at-doc lint <Handle>`, the check `finish` runs, not `validate` (item 2); `work-on-task` names the kind's schema and these steps through the partial `_partials/finding-output`, which also takes the `checklists/finding` guidance of item 7 in P3 (items 3 to 7).

> Amended by [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md): `finish` checks the Run's Findings with `at-doc lint` instead of its own kind check (still a Failed Run on errors) and approves them with `at-doc approve` (item 4).

Term added to `CONTEXT.md`: Finding Kind. Amends [Sets and iteration](TICKET-0012-sets-and-iteration.md) (`finding` gains `kind` and `items`) and [Task model](TICKET-0007-task-model.md) (a Finding that violates its kind is a Failed Run, not an automatic Blocker). No ADR.

1. **Structured Findings**: yes. A Finding carries machine-readable claims, so Findings can be combined by a Tool. Agents only name and summarise.
2. **Placement**: the claims are a list `items` in the frontmatter, checked by the existing schema validation and queryable with `at-doc find --where`. No fenced block in the body, no sidecar file.
3. **Finding Kinds**: `finding` gets a required field `kind`. A kind is declared like a fact kind or an `x-rels` entry, independent of any template:
   - Files: `dist/types/finding.kind-<name>.schema.json` (framework), the same naming in `<ws>/.agent-tools/types/` (Workspace). A kind defines the item schema (closed) and may declare `x-key` and `x-merge` (see 6, 9).
   - The base `finding` schema stays closed; `items` is generic there and narrowed by the kind. Two declarations of the same kind are a load error, as for Type Extensions.
   - Templates and Tasks name the kind in outputs: `outputs: [{type: finding, kind: module-summary}]`. `at-template lint` and `at-task create` check that the kind exists.
   - Built-in kind `note` with no `items`, for prose-only results.
4. **Validation**: `at-task finish` validates each Finding against its kind as part of its output checks. A violation is a **Failed Run** (`release`, attempt counted, Blocker only above the attempts limit); the violations are shown to the next attempt's Prompt in its "previous attempt" section ([Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md)). Agents can check first with the Agent Command `at-doc validate <Handle>` (P2; until then `finish` is the only check).
5. **Item shape** (every kind):
   ```yaml
   kind: module-summary
   evidence:                       # the Document's generic Evidence Anchors
     - {name: parse-loop, path: legacy/src/parser.c, lines: "10-42"}
   items:
     - key: symbol:legacy/src/parser.c#parse_loop
       confidence: observed        # $defs/confidence
       evidence: [parse-loop]      # names of top-level evidence entries
       responsibility: …           # kind fields, flat
   ```
   - `key` and `confidence` are required; `evidence` is a list of names of the Document's `evidence` entries (one anchor mechanism, hashed and stale-checked by `common`; one anchor may back several items). Whether `evidence` is required is declared per kind.
   - Kind-specific fields are flat in the item (no `attrs`); the kind schema is closed.
6. **Keys**: a Fact id whenever the item is about a Fact entity; otherwise a string matching the kind's `x-key: {pattern, description}`, checked by lint. Keys are unique within one Finding; a duplicate is a schema violation (Failed Run). Until Facts exist (P3), keys follow the kind's pattern only.
7. **Body**: free and optional, for observations that do not fit the kind and for open questions. Merging never reads it; reduce Agents may. Whatever must survive a merge belongs in `items`. The analyst templates and the `checklists/finding` partial say so.
8. **Changing a kind**: an incompatible change gets a new kind name (`module-summary-2`); a compatible change (e.g. a new optional field) keeps it. No version field. Lint reports an approved Finding that no longer conforms as a `kind-mismatch` warning (frozen, like `stale-evidence`); a draft one is an error.
9. **Merging**: fixed now: items are grouped by (kind, key), and a kind schema may declare per field `x-merge: union | same | max | min | first` (`same`: differing values are a conflict, left to a reduce Agent or the human). `x-merge` is reserved and its value checked by lint; nothing uses it before P7. The merge operation (most likely an `at-doc` operation, since Findings are Documents), the merged output's Document Type and how conflicts are reported are decided in P7.
10. **Unchanged**: Findings stay approved automatically on `finish`, without Review, and are used only as input for reduce Tasks.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/019-structured-findings.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.605967000Z r1 agent:author — imported
