---
id: T-01MB6B2S7AWVNYVH0GMMQN4A49
handle: T-0174
type: task
title: Regex rules in Extractors
status: done
revision: 8
created: 2026-12-31T15:21:47.502499243Z
updated: 2026-12-31T20:32:38.897638004Z
author: agent:meta
refs:
  - id: T-01MB6B2P468AD38AHPR1SF819P
    rel: depends-on
    handle: T-0173
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: input
    handle: TICKET-0214
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB6B0E0SBSA9S3X6GXPQJHK7
    rel: input
    handle: TICKET-0210
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: input
    handle: TICKET-0018
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MAZBND11MVRMCXK08FZ0WGM6
    rel: input
    handle: TICKET-0172
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAZEGEF2PCZXJBRE2G3PY6X6
    rel: input
    handle: TICKET-0174
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB6VNCDW66QB185DBTNPMSST
    rel: input
    handle: TICKET-0216
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB6VN3QSN2VBFYK8PRGAT3TE
    rel: input
    handle: TICKET-0215
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: detailed-by
    handle: TICKET-0214
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB6VNCDW66QB185DBTNPMSST
    rel: detailed-by
    handle: TICKET-0216
    pins:
      preflight:
        revision: 3
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0210
    glob: roadmap/ticket/TICKET-0210-*.md
  - name: t0018
    glob: roadmap/ticket/TICKET-0018-*.md
  - name: t0172
    glob: roadmap/ticket/TICKET-0172-*.md
  - name: t0174
    glob: roadmap/ticket/TICKET-0174-*.md
  - name: rules
    glob: roadmap/ticket/TICKET-0216-*.md
  - name: kinds
    glob: roadmap/ticket/TICKET-0215-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
  - path: tools/facts/src/main/resources/facts/extractor.schema.json
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build items 3 and 4 of [Extractors and chunks](roadmap/ticket/TICKET-0210-extractors-and-chunks.md) (input `t0210`): `rules[]` in the declaration of an Extractor, run by `scan` over the files of the scan roots, for declarations in `.agent-tools/extractors/` and built-in ones alike; the target of a relation found by kind and name, written only when exactly one entity matches. [Detailing the rules of Extractors](roadmap/ticket/TICKET-0216-detailing-the-rules-of-extractors.md) (input `rules`) has the format and its meaning, [Kinds shared between Extractors](roadmap/ticket/TICKET-0215-kinds-shared-between-extractors.md) (input `kinds`) which kinds an Extractor may write, through rules and `ingest` alike. This Task ships no Extractor with rules; T-0175 and T-0176 do. The kinds they declare need a second built-in declaration to test against: the tests bring their own.

- **A bad declaration** is refused when it is read (exit 2, naming the file and the rule): an invalid regex, a group that does not exist, an undeclared or closed kind, an end the kind does not allow.
- **A slow regex** (C5): a budget of character reads per rule and file, growing with the file's size, never a time limit. When it runs out, or the regex overflows the stack, the rule yields nothing for that file, the Scan goes on and `warnings` names both. The same holds for `ignore` regexes.
- **Relations left out** (C6): per relation kind `unresolved` and `ambiguous`, in the result of `scan` and in the Scan's manifest, as numbers only; `ingest` carries them over. Scans written before, whose manifest has no such numbers, stay readable.
- **Rules or a command** (C7): `ingest` for an Extractor with `rules` is refused (exit 2). The manifest lists the Extractors whose rules ran.

The help of `scan`, `ingest` and `kinds` and the row of `facts` in `architecture/README.md` describe the rules, the numbers and the budget.

Tests: a Workspace's own rule file yields entities and relations with correct locations and hashes, over several lines and in files with CRLF too; matches inside an `ignore` region are dropped, except for a rule with `ignore: false`; two overloads with their signature in the key are two entities with one name, and a relation to that name is ambiguous; the same id found again keeps the first match and every relation; unresolved and ambiguous targets are counted and not written; a shared kind is accepted from rules and from `ingest`, a closed one refused; each bad declaration is refused; a regex that backtracks without end stops with a warning and the other Facts are written; the same sources give the same Facts twice. Test sources are small and made up for the purpose.

## Clarifications

### C1 — 2026-12-31T20:08:22.149564289Z preflight [agent, grilling]

**Question**: Which kinds may an Extractor write? [decision]

**Answer**: Those it declares and those the shipped Extractors declare (symbol, table, imports, calls and so on), through rules and through ingest. The kinds scan produces itself stay closed: file, directory, build-unit, chunk, contains, depends-on.

### C2 — 2026-12-31T20:08:24.678368574Z preflight [agent, grilling]

**Question**: What does a rule emit? [detail]

**Answer**: An entity, a relation or both. Placeholders: ${group} for a named group, ${file.path} and ${file.name} for the file; the key defaults to ${file.path}#${name}. An end of a relation is file (the file being read), entity (the one the rule emits) or {kind, name}, looked up after all rules have run. An attribute whose group did not match is left out; without a name or key the match yields nothing.

### C3 — 2026-12-31T20:08:27.298269334Z preflight [agent, grilling]

**Question**: How do rules avoid comments and strings? [detail]

**Answer**: An Extractor lists ignore regexes per file selection, for comments and strings; a match that starts inside such a region is dropped. A rule switches this off with ignore: false, e.g. to find SQL inside strings.

### C4 — 2026-12-31T20:08:29.814672655Z preflight [agent, grilling]

**Question**: What does the regex run over, and which lines does a Fact get? [detail]

**Answer**: The whole text of the file; ^ and $ match at every line, other flags go into the regex. The location is the lines of the match without whitespace at its edges. Binary files are skipped.

### C5 — 2026-12-31T20:08:32.582291967Z preflight [agent, grilling]

**Question**: How is a slow regex bounded? [Task]

**Answer**: By a budget of character reads per rule and file that grows with the file's size, not by time, so that every machine finds the same Facts. When it runs out, or the regex overflows the stack, the rule yields nothing for that file, the Scan goes on and a warning names both.

### C6 — 2026-12-31T20:08:35.224243397Z preflight [agent, grilling]

**Question**: How detailed are the numbers of relations left out? [Task]

**Answer**: Per relation kind {unresolved, ambiguous}, in the result of scan and in the manifest, without a list; ingest carries them over from the Scan it builds on.

### C7 — 2026-12-31T20:08:37.887312174Z preflight [agent, grilling]

**Question**: Can one Extractor have both rules and ingested Facts? [Task]

**Answer**: No. With rules its Facts come only from scan, and ingest for it is refused with exit 2; one that needs both is split into two.

### C8 — 2026-12-31T20:10:49.117553330Z preflight [user, grilling]

**Question**: Where is the signature of an entity kept, and does it belong to the id? [detail]

**Answer**: name stays the plain name; signature is an attribute filled from a named group, whitespace reduced to single spaces. In languages with overloading (Java, C++, TypeScript) it is also part of the id, always and not only when a second overload exists; elsewhere (Python, JavaScript, C) the id stays path#name.

**Why**: The human asked to track both name and signature, so that overloads stay separate entities; a changed parameter then changes the id.

**Proposed**: One entity for all overloads, with the location and attributes of the first match

### C9 — 2026-12-31T20:10:51.696748182Z preflight [agent, grilling]

**Question**: Do other kinds need something like a signature? [detail]

**Answer**: Only where the name alone does not identify the thing: an endpoint has the HTTP method and the path in its name. table, config-key and entry-point need none. The rule format needs nothing extra; T-0175 and T-0176 settle the details.

### C10 — 2026-12-31T20:10:54.414917244Z preflight [agent, grilling]

**Question**: What happens when the same id is found again? [detail]

**Answer**: One entity, with the location and attributes of the first match by path, then line; between Extractors the shipped ones come first, then the Workspace's by name. Every relation is kept with its own place.

## History

- 2026-12-31T15:21:47.452961573Z r1 agent:meta create content — created
- 2026-12-31T19:39:55.788761864Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T20:08:22.149564289Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-31T20:08:24.678368574Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2026-12-31T20:08:27.298269334Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2026-12-31T20:08:29.814672655Z agent:coder log lifecycle — decision C4 [agent, grilling]
- 2026-12-31T20:08:32.582291967Z agent:coder log lifecycle — decision C5 [agent, grilling]
- 2026-12-31T20:08:35.224243397Z agent:coder log lifecycle — decision C6 [agent, grilling]
- 2026-12-31T20:08:37.887312174Z agent:coder log lifecycle — decision C7 [agent, grilling]
- 2026-12-31T20:10:49.117553330Z agent:coder log lifecycle — decision C8 [user, grilling]
- 2026-12-31T20:10:51.696748182Z agent:coder log lifecycle — decision C9 [agent, grilling]
- 2026-12-31T20:10:54.414917244Z agent:coder log lifecycle — decision C10 [agent, grilling]
- 2026-12-31T20:11:37.502138722Z agent:coder log lifecycle — recorded in TICKET-0215: C1; recorded in TICKET-0216: C2, C3, C4, C8, C9, C10
- 2026-12-31T20:11:42.655031263Z r3 agent:coder refine content {description, outputs, inputs} — refined
- 2026-12-31T20:11:45.943523860Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled the format of rules, signatures, shared kinds, the budget for slow regexes and the numbers of relations left out (C1 to C10), recorded in TICKET-0215 and TICKET-0216, and added both and architecture/README.md to the Task.; waiting for approval
- 2026-12-31T20:12:30.171744774Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T20:12:43.537400924Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T20:23:33.475156608Z agent:coder log lifecycle — Built test-first: rules and ignore in the declaration of an Extractor (domain.Rule), run by usecase.RunRules, shared and closed kinds in KindRegistry, relations-left-out in the result and the manifest. Full mvn verify green (4:49). In a scratch Workspace 5000 generated files with 100000 entities and 105000 relations took 8 s and 864 MB, 1.9 s without rules
- 2026-12-31T20:23:39.184550557Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: scan runs the regex rules of the shipped and the Workspace's Extractors, an Extractor may write the shipped kinds, and relations without exactly one target are counted; beyond the outputs look at usecase/RunRules and domain/MeteredText, above all that an exhausted ignore regex also silences the rules that rely on it in that file, that matches whose attributes do not fit their kind are left out with a warning, that rules run on a thread with a 256 MB stack so that long comments do not overflow it, that files is language and glob together when both are given, and that a rule loads a file whole, with no limit for a very large one.; waiting for review
- 2026-12-31T20:32:38.896773472Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0175
