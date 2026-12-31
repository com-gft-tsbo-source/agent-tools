---
id: T-01MB6A807AVRKX4Y4894HMPBQ4
handle: T-0171
type: task
title: Detail p8
status: done
revision: 6
created: 2026-12-31T15:07:09.935187386Z
updated: 2026-12-31T15:31:55.807516223Z
author: agent:meta
refs:
  - id: PLAN-01MB697C6F2X7BF9C3125E52H7
    rel: input
    handle: PLAN-0006
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: input
    handle: MAP-0001
    via:
      - glob
    pins:
      preflight:
        revision: 9
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: input
    handle: TICKET-0183
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB66JMK5897CKFS1KSHFK83Q
    rel: input
    handle: TICKET-0208
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: input
    handle: TICKET-0198
    via:
      - glob
    pins:
      preflight:
        revision: 4
group: p8
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: plan
    id: PLAN-0006
  - name: phase
    glob: architecture/roadmap/phase-8-*.md
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: method
    glob: research/legacy-transformation-method.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: review-close
    glob: roadmap/ticket/TICKET-0208-*.md
  - name: detail-p7
    glob: roadmap/ticket/TICKET-0198-*.md
outputs:
  - path: architecture/roadmap/phase-8-analysis-at-scale-tools.md
task-type: group-detail
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 3
  policy: v2
---
Derive the Tasks of this Group, `p8`, as its first Task ([Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) items 8, 9 and 13, input `modes`, amending [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 1, input `uninterrupted`): create them from the phase file of P8 (input `phase`) and the tickets it links, with Deliverables and a 'done when' list in the phase file, and complete the Group's description with its working rules, modelled on those of `p7` (`at-task group show p7`). It builds on [Detailing P7](roadmap/ticket/TICKET-0198-detailing-p7.md) (input `detail-p7`), on the Transformation Plan (input `plan`), on the Map (input `map`) and on [Legacy Transformation Method](research/legacy-transformation-method.md) (input `method`), a planning note, not a decision.

Settle the Tool side of the Map's fog "Analysis at scale" and every open ticket the phase file gives to P8, [A Finding Executable](roadmap/ticket/TICKET-0055-a-finding-executable.md) and [Instance Tasks and their Group's other defaults](roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md): each is decided, an `awaits` of the one P8 Task it affects, or given to a later phase; open tickets are never named by input glob. Go through the other open tickets too and say which phase each belongs to.

Derive the Tasks in one grilling session with the human, as Detail P7 (T-0136) did: call the Skill tool with `agent-tools-core:grilling`, right after this Task's Preflight, recording each decision as soon as it is settled as a Clarification, one `at-task log <this Task> --decided-by <user|agent> --session grilling --question … --message …` per decision ([Clarifications in the Task file](roadmap/ticket/TICKET-0192-clarifications-in-the-task-file.md), [Clarifications in a grilling session](roadmap/ticket/TICKET-0193-clarifications-in-a-grilling-session.md)). Record the Detailing in one Detail ticket naming every new Task, resolved with `--session grilling`, each item of its Resolution ending in its mark, and in one decision ticket per decision made or changed.

One small Task builds items 7, 9 and 10 of [The review and the closing of a Group as special Tasks](roadmap/ticket/TICKET-0208-the-review-and-the-closing-of-a-group-as.md) (input `review-close`). The last Tasks of `p8` are its review (`group-review`) and its closing (`group-close`), created last; until P9 brings their templates, write the procedure of that ticket (items 2, 3 and 5, the fix Tasks included) into their descriptions. Detail no other Group. The new Tasks and tickets have no Handles yet: the finish summary names them.

## Clarifications

### C1 — 2026-12-31T15:11:40.609781368Z execute [agent, grilling]

**Question**: Do multi-step link traversal and ranked or semantic search over Documents stay in P8? [decision]

**Answer**: No: the traversal goes to P8b, ranked and semantic search to P12; everything else in the phase file stays in P8.

**Why**: P8b builds a relationship graph over all stores, and nothing needs ranked search before P12 runs real analysis.

### C2 — 2026-12-31T15:11:43.627129969Z execute [agent, grilling]

**Question**: Which regex Extractors ship? [decision]

**Answer**: Java, Python, JavaScript/TypeScript, C/C++ and SQL, giving symbol, table, endpoint, config-key and entry-point with the relations defines, imports, reads, writes and wires; calls is declared, but only external Extractors fill it; Workspaces add languages as rule files.

**Why**: Regex rules find declarations and imports well, calls badly.

### C3 — 2026-12-31T15:11:46.634034835Z execute [agent, grilling]

**Question**: What is the format of rules[]? [decision]

**Answer**: A rule has a file selection (language or glob), a Java regex with named groups and the Fact it emits, its key, name and attributes filled from the groups. A relation names its target by kind and name and is written only when exactly one entity matches; otherwise it is left out and the Scan reports how many were unresolved or ambiguous.

**Why**: The Fact Base never holds a guess.

### C4 — 2026-12-31T15:11:49.619134509Z execute [agent, grilling]

**Question**: Is there a search command for terms, ORM mappings and SQL as a Set generator? [decision]

**Answer**: No: ORM and SQL hits become Facts through the Extractors, find --format jsonl feeds Sets, and for plain terms a Set's command calls grep.

### C5 — 2026-12-31T15:11:52.483759921Z execute [agent, grilling]

**Question**: Does scan split large files into chunk entities? [decision]

**Answer**: Yes, text files above a configurable size (default 1000 lines), at the start of a known symbol, else at a blank line, else at the limit; chunks do not overlap and together cover the whole file.

### C6 — 2026-12-31T15:11:55.403506929Z execute [agent, grilling]

**Question**: Where do models and mappings keep their content? [decision]

**Answer**: In structured frontmatter, as a Finding's items, the body for prose only. One type model for technical, domain and target models, told apart by a field; a mapping belongs to one model and maps Fact patterns to its elements; its Handle prefix is MAPPING.

**Why**: at-reflexion reads them without parsing text; MAP is the Roadmap's prefix.

### C7 — 2026-12-31T15:11:58.638196806Z execute [agent, grilling]

**Question**: Is at-reflexion a Tool of its own, and what is its result? [decision]

**Answer**: Yes: it reads Facts through at-facts and Documents through at-doc and writes each result as a reflexion Document, written once, never edited, without Review, pinning the model, the mapping and the Scan. The human approves models and explained divergences, not reports.

### C8 — 2026-12-31T15:12:01.532643813Z execute [agent, grilling]

**Question**: One rule Document per business rule or a catalogue per sub-component? [decision]

**Answer**: One Document per rule; reviewing hundreds of them is P12's topic Review at scale. A glossary is one Document per scope with many terms.

**Why**: Specs can cite a single rule, and it can be superseded alone.

### C9 — 2026-12-31T15:12:04.354200692Z execute [agent, grilling]

**Question**: How are Findings merged, and is there an at-finding (TICKET-0055)? [decision]

**Answer**: at-doc merge, whose result is a Finding of the same kind. Under x-merge same, differing values are left out of the merged item and listed as conflicts with their sources; a conflict is a result, not a failure. No at-finding: TICKET-0055 closes with no.

**Why**: Merged Findings can be merged again, as reduce trees need; merge alone does not justify a Frontend.

### C10 — 2026-12-31T15:12:07.351979925Z execute [agent, grilling]

**Question**: How does a Loop repeat until a condition holds? [decision]

**Answer**: It takes until instead of for-each; next creates one round at a time and checks the condition after each. The condition is a template or a command, as filter is. max-rounds is mandatory, and reaching it raises a Blocker.

**Why**: A Loop never runs on unnoticed.

### C11 — 2026-12-31T15:12:10.323356344Z execute [agent, grilling]

**Question**: How are Documents and Groups scoped to a sub-component? [decision]

**Answer**: An optional field scope, a plain path such as billing/invoicing without a registry; filtering on a scope includes everything below it; it hides nothing and restricts no references. TICKET-0105 stays open for P12.

### C12 — 2026-12-31T15:12:13.414515573Z execute [agent, grilling]

**Question**: Does a Loop batch by tokens? [decision]

**Answer**: Yes, batch-tokens: <n> as an alternative to batch, estimated as bytes / 4 from the item's size, without a tokenizer library. An item above the budget gets a batch of its own; an item without a size makes the expansion fail with a clear message.

### C13 — 2026-12-31T15:12:16.515183881Z execute [agent, grilling]

**Question**: Do Instance Tasks take their Group's other defaults (TICKET-0159)? [decision]

**Answer**: Yes, as a Task created in the Group does, the step's own fields winning, merged when the Loop is created, as its preflight, quality-check and consult blocks are; existing Loops stay as they are.

### C14 — 2026-12-31T15:19:08.287872356Z execute [agent, grilling]

**Question**: What does at-reflexion compare? [decision]

**Answer**: Every Fact relation between two mapped entities counts as an arrow between their model elements. An entity belongs to at most one element, the first matching entry of the mapping; a symbol without a match of its own takes its file's element; relations inside one element are ignored; a model relation may name the relation kinds it expects, without them any kind counts.

### C15 — 2026-12-31T15:19:11.073787362Z execute [agent, grilling]

**Question**: Where does the explanation of a tolerated divergence or absence go, and when has a comparison converged? [decision]

**Answer**: Into the model, as a list explained with the two elements, the verdict and a reason, so the approval of the model covers it; the report counts those separately. It has converged when no unexplained divergence or absence is left; a command checks this by exit code, for a Loop's until. Drafts can be compared too.

### C16 — 2026-12-31T15:19:14.161752609Z execute [agent, grilling]

**Question**: How does one Fact Base serve the legacy model and the check of Target Source? [decision]

**Answer**: One Scan covers both roots; each mapping has covers, a list of path globs, and only files inside it count as unmapped.

### C17 — 2026-12-31T15:19:17.071487651Z execute [agent, grilling]

**Question**: Who draws the diagram in a view Document? [decision]

**Answer**: at-reflexion diagram <model> prints it as Mermaid, optionally with the verdicts of a report. P8 ships the type view with a body skeleton and a ref to its model; the Prompt that writes views comes in P12.

### C18 — 2026-12-31T15:19:20.047653409Z execute [agent, grilling]

**Question**: Which Tasks does p8 have? [detail]

**Answer**: 1 review and closing of a Group in at-task (0208); 2 Group defaults for Instance Tasks; 3 regex rules in Extractors; 4 Extractors for source languages; 5 Extractors for SQL, endpoints, configuration and entry points; 6 chunks; 7 at-facts; 8 scope on Documents and Groups; 9 Document Types for models and mappings; 10 at-reflexion, comparison and report; 11 at-reflexion, convergence, diff and diagram; 12 merging Findings; 13 Loops that repeat until a condition holds; 14 batching by tokens; 15 P8 review; 16 Close P8.

### C19 — 2026-12-31T15:19:23.204339765Z execute [agent, grilling]

**Question**: Which order, roles and working rules? [detail]

**Answer**: One chain in this order, as in P7; coder for 1 to 14, reviewer for 15, meta for 16; all review: human, which the Interaction Mode overrides; the working rules of p7, and test sources are small, made up for the purpose and never taken from the Test Project; one branch p8/group, one commit per Task.

### C20 — 2026-12-31T15:19:26.345918060Z execute [agent, grilling]

**Question**: Where do the decisions go? [detail]

**Answer**: Four decision tickets by subject (Extractors and chunks; models, mappings and reflexion; merging Findings; repeating Loops, scope and token batching); 0055 and 0159 are resolved with their own answers; one Detail ticket Detailing P8 names all Tasks.

### C21 — 2026-12-31T15:19:29.393631601Z execute [agent, grilling]

**Question**: When is P8 done? [detail]

**Answer**: One item per Task 1 to 14, and: with the stub adapter a Loop with until repeats model, mapping and comparison in a scratch Workspace until converged; a Scan of a generated codebase with 5000 files finishes and the review records its time and memory; mvn verify is green and README, CONTEXT.md, VISION and the contracts match.

### C22 — 2026-12-31T15:19:32.490687997Z execute [agent, grilling]

**Question**: What changes on the Map and in later phases? [detail]

**Answer**: The Map's entry Analysis at scale keeps only P12's part (analysis prompts, review at scale, second Test Project, ranked and semantic search); P8b's phase file gets the link traversal, P12's the search.

## History

- 2026-12-31T15:07:09.892853154Z r1 agent:meta create content — created
- 2026-12-31T15:07:32.733776700Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-31T15:07:55.378944325Z agent:meta log lifecycle — Preflight: nothing found; checked the description against its inputs, the tickets the phase file links (0016 to 0019, 0055, 0138, 0155, 0159, 0172, 0174, 0208), 0209, PLAN-0006, P8b, P8c, P9 and P12, and the 11 open tickets: 0055 and 0159 are P8's and settled in the session, 0177 to 0180 belong to P8b, 0163, 0166 and 0207 to P9, 0056 to P10, 0105 to P12
- 2026-12-31T15:07:59.460444273Z r3 agent:meta [in-progress → open] finish lifecycle — finished the Preflight: The Preflight found nothing open and changed nothing.
- 2026-12-31T15:08:04.593064546Z r4 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-31T15:11:40.609781368Z agent:meta log lifecycle — decision C1 [agent, grilling]
- 2026-12-31T15:11:43.627129969Z agent:meta log lifecycle — decision C2 [agent, grilling]
- 2026-12-31T15:11:46.634034835Z agent:meta log lifecycle — decision C3 [agent, grilling]
- 2026-12-31T15:11:49.619134509Z agent:meta log lifecycle — decision C4 [agent, grilling]
- 2026-12-31T15:11:52.483759921Z agent:meta log lifecycle — decision C5 [agent, grilling]
- 2026-12-31T15:11:55.403506929Z agent:meta log lifecycle — decision C6 [agent, grilling]
- 2026-12-31T15:11:58.638196806Z agent:meta log lifecycle — decision C7 [agent, grilling]
- 2026-12-31T15:12:01.532643813Z agent:meta log lifecycle — decision C8 [agent, grilling]
- 2026-12-31T15:12:04.354200692Z agent:meta log lifecycle — decision C9 [agent, grilling]
- 2026-12-31T15:12:07.351979925Z agent:meta log lifecycle — decision C10 [agent, grilling]
- 2026-12-31T15:12:10.323356344Z agent:meta log lifecycle — decision C11 [agent, grilling]
- 2026-12-31T15:12:13.414515573Z agent:meta log lifecycle — decision C12 [agent, grilling]
- 2026-12-31T15:12:16.515183881Z agent:meta log lifecycle — decision C13 [agent, grilling]
- 2026-12-31T15:19:08.287872356Z agent:meta log lifecycle — decision C14 [agent, grilling]
- 2026-12-31T15:19:11.073787362Z agent:meta log lifecycle — decision C15 [agent, grilling]
- 2026-12-31T15:19:14.161752609Z agent:meta log lifecycle — decision C16 [agent, grilling]
- 2026-12-31T15:19:17.071487651Z agent:meta log lifecycle — decision C17 [agent, grilling]
- 2026-12-31T15:19:20.047653409Z agent:meta log lifecycle — decision C18 [agent, grilling]
- 2026-12-31T15:19:23.204339765Z agent:meta log lifecycle — decision C19 [agent, grilling]
- 2026-12-31T15:19:26.345918060Z agent:meta log lifecycle — decision C20 [agent, grilling]
- 2026-12-31T15:19:29.393631601Z agent:meta log lifecycle — decision C21 [agent, grilling]
- 2026-12-31T15:19:32.490687997Z agent:meta log lifecycle — decision C22 [agent, grilling]
- 2026-12-31T15:24:06.398495027Z agent:meta log lifecycle — recorded in TICKET-0210: C2 to C5; TICKET-0211: C6 to C8, C14 to C17; TICKET-0212: C9; TICKET-0213: C1, C10 to C12; TICKET-0055: C9; TICKET-0159: C13; TICKET-0214 (Detailing P8): C18 to C22
- 2026-12-31T15:24:09.469413698Z agent:meta log lifecycle — Recorded: T-0172 to T-0187 in p8, the Group's rules, the phase file, MAP-0001 with only P12's part of Analysis at scale, P8b, P12, VISION's P8 row, CONTEXT.md; at-task, at-roadmap, at-doc and at-template lint without errors, all links resolve, four Prompts rendered; parked: none
- 2026-12-31T15:24:15.039121155Z r5 agent:meta [in-progress → in-review] finish lifecycle — finished: Detailed P8: Tasks T-0172 to T-0187 in Group p8, decision tickets TICKET-0210 to TICKET-0213, TICKET-0055 and TICKET-0159 resolved, Detail ticket TICKET-0214, the phase file with Deliverables and Done when, the Group's rules; beyond the outputs look at the new terms in CONTEXT.md (Chunk, High-level Model, Mapping, Reflexion Report, View, Business Rule, Scope, Loop), MAP-0001's Not yet specified, P8b, P12 and VISION's P8 row, and at what the descriptions leave to the Preflights.; inputs changed since the start: new Detail ticket TICKET-0214, MAP-0001 r9→r10; waiting for review
- 2026-12-31T15:31:55.807030315Z r6 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0172
