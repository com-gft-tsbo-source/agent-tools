---
id: T-01M7WEHAERRVGM1EXFBGTYNB0H
handle: T-0031
type: task
title: Fix the doc drift found by the P2 review
status: done
revision: 5
created: 2026-11-20T12:22:39.848398000Z
updated: 2026-11-20T14:09:36.950965800Z
author: agent:meta
refs:
  - id: T-01M75EDED889TJS6PYN1ATKPAT
    rel: depends-on
group: p2
role: meta
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/072-fixing-the-p2-doc-drift.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2-review.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: vars-layers
    glob: architecture/roadmap/tickets/039-*.md
  - name: template-stdin
    glob: architecture/roadmap/tickets/064-*.md
  - name: filters
    glob: architecture/roadmap/tickets/049-*.md
  - name: output-fields
    glob: architecture/roadmap/tickets/050-*.md
  - name: review-executable
    glob: architecture/roadmap/tickets/053-*.md
  - name: frontends
    glob: architecture/roadmap/tickets/054-*.md
  - name: frontend-details
    glob: architecture/roadmap/tickets/065-*.md
  - name: self-hosting
    glob: architecture/roadmap/tickets/010-*.md
outputs:
  - path: architecture/roadmap/phase-2-specs-and-documents.md
  - path: CONTEXT.md
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Bring the phase file, `CONTEXT.md` and `architecture/README.md` in line with the tickets and the code: findings 11, 12, 13, 15 and 16 of the P2 review, as [Fixing the P2 doc drift](architecture/roadmap/tickets/072-fixing-the-p2-doc-drift.md) decides. That ticket (input `decision`) holds every fact to write; this description only sums it up.

**No code changes.** The Group's test-first, CliHarness, `--format md` and `mvn verify` rules do not apply to this Task. Instead, check that every relative link you write resolves. Work on branch `p2/doc-drift`, one commit per finding.

1. **Finding 11, phase file Deliverable 6**: replace "A render starts `at-doc` only when its template uses a `vars` key that only the Brief or the workspace config holds." with the layered-`vars` rule of 072 item 2 (inputs `vars-layers` and `template-stdin`).
2. **Finding 12, phase file Deliverable 10 and Done when 10**: name the commands that take `--filter` and those that take `--format fields:`/`print:`, what `--filter` replaced and which flags stay; Done when 10 names the flags that are gone (072 item 3; inputs `filters` and `output-fields`).
3. **Finding 13, phase file Deliverables 2, 4, 5 and Done when 3**: three Executables; `at-spec` and `at-review` with `show`, `list`, `lint` for their own types; `import` only in `at-doc` and `at-spec`; the two Review Report lint rules (072 items 4 and 5; inputs `review-executable`, `frontends`, `frontend-details`). `at-review show` takes no `--filter`.
4. **Finding 15, `CONTEXT.md`**: reword "Workspace" and add "Self-hosting Workspace" after it, verbatim as 072 item 6 gives them.
5. **Finding 16, `architecture/README.md` layout**: replace the `prompts/` and `types/` lines, verbatim as 072 item 7 gives them, keeping the column alignment of the tree.

Write the phase file in its own style: facts with the ticket links, no history. Add a link to [Fixing the P2 doc drift](architecture/roadmap/tickets/072-fixing-the-p2-doc-drift.md) where you rewrite. Touch nothing else: not the map, not the Tools table or `plugins/` in the README, not "Snapshot" or "effective schema", not the "Decision:" lines of the review file (T-0029 records the outcomes).

In the finish summary, name the lines a reviewer should compare with 072.

## History

- 2026-11-20T12:22:39.828258800Z agent:meta — created
- 2026-11-20T13:57:15.772994200Z agent:meta — updated description, inputs, outputs
- 2026-11-20T14:00:05.137995700Z agent:meta [open → in-progress] — started
- 2026-11-20T14:00:24.597095600Z agent:meta — Finding 11: Deliverable 6 states the layered vars of at-task and that at-template render always fetches the Brief.
- 2026-11-20T14:00:45.256669100Z agent:meta — Finding 12: Deliverable 10 names the commands with --filter and with fields:/print:, what --filter replaced and the flags that stay; Done when 10 names the flags that are gone.
- 2026-11-20T14:01:05.135904700Z agent:meta — Finding 13: Deliverables 2, 4, 5 and Done when 3 name three Executables, at-review with show/list/lint but no import, and the two Review Report lint rules.
- 2026-11-20T14:01:15.250501600Z agent:meta — Finding 15: CONTEXT.md rewords Workspace and adds Self-hosting Workspace, verbatim from 072 item 6.
- 2026-11-20T14:01:31.730665100Z agent:meta — Finding 16: the README layout shows prompts/[<role>/]<name>.md with _partials/ and the body skeletons in types/; every new relative link resolves.
- 2026-11-20T14:01:34.255342100Z agent:meta [in-progress → in-review] — finished: Phase file Deliverables 2, 4, 5, 6, 10 and Done when 3, 10, CONTEXT.md Workspace and Self-hosting Workspace, and the README prompts/ and types/ lines now match ticket 072; a reviewer should compare Deliverable 10 and the Review Report lint rules in Deliverable 4 with 072 items 3 and 4.; waiting for review
- 2026-11-20T14:09:36.949966100Z human:tsbo [in-review → done] — approved in REVIEW-0033
