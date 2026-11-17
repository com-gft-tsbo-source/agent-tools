---
id: T-01M75EDCXD8AD9V8753ZR81695
handle: T-0007
type: task
title: Import the hand-written ADRs into docs/
status: done
revision: 12
created: 2026-11-11T13:57:59.358026500Z
updated: 2026-11-17T12:42:59.392035000Z
author: agent:meta
refs:
  - id: T-01M75EDBCCSNPX4FMGYVZZPX23
    rel: depends-on
  - id: T-01M75EDBXVBS4069041CR026AX
    rel: depends-on
group: p2
role: coder
rework: 0
attempts: 0
blockers: []
template: work-on-task
outputs:
  - path: docs/adr/ADR-0001-two-identities-per-document-internal-doc.md
  - path: docs/adr/ADR-0002-tool-clis-are-derived-at-runtime-from-th.md
  - path: docs/adr/ADR-0003-a-single-open-blocker-stops-all-processi.md
  - path: docs/adr/ADR-0004-go-text-template-as-the-single-template.md
  - path: docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md
  - path: docs/adr/ADR-0006-tools-call-each-other-in-process-through.md
  - path: architecture/CLAUDE.md
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/045-moving-the-adrs-into-docs.md
  - name: store
    glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: conventions
    glob: architecture/CLAUDE.md
---
The six hand-written ADRs in architecture/adr/ move into the doc store as docs/adr/ADR-000N-<slug>.md. From then on ADRs (and specs) are written only through at-spec. The rules are in 'Moving the ADRs into docs/' (input decision), which amends item 10 of 'Spec/ADR tool and document store' (input store); its table maps each old file name to the imported one.

## Scope

1. Import: `at-spec import architecture/adr` with AGENT_TOOLS_COMMON_AUTHOR=agent:coder. It keeps the Handles ADR-0001 to ADR-0006 and the status approved, assigns revision 1 and rewrites the relative links in the bodies; it must write exactly the six files named as outputs. import leaves its source in place: after a clean import, delete architecture/adr/ as a whole, with no stub. There are no hand-written specs.
2. Links in every active file: replace each link to architecture/adr/... with the imported file in docs/adr/, in the same change. The files are architecture/VISION.md, architecture/README.md, the phase files architecture/roadmap/phase-*.md, architecture/roadmap/map.md, CLAUDE.md, tools/CLAUDE.md and architecture/CLAUDE.md. A Markdown link keeps its text (ADR 0005) and gets the new relative path as its target; a path in code format becomes the new path. Find them with a search for 'adr/' and check each hit: research/legacy-transformation-method.md only shows a directory layout of a target Workspace and stays unchanged.
3. Old location as a fact: where an active file names architecture/adr/ as the place of the ADRs, it now says docs/adr/. This covers README's layout tree and its note on hand-written ADRs, the gist of 'Repository layout' in map.md ('ADRs in docs/adr/ (since P2)'), VISION's status line and the 'Where truth lives' line in CLAUDE.md.
4. Untouched: closed tickets in architecture/roadmap/tickets/, done Task files in tasks/ and the Documents in docs/ (e.g. the Review Reports) keep their links, even though they then point nowhere.
5. Authoring convention: in architecture/CLAUDE.md, replace the section 'Hand-written ADRs and specs' with the at-spec workflow. An Agent runs `at-spec create --type adr --title ...` (the body skeleton is the house format), edits the body in the file, then runs `at-spec revise` and `at-spec submit`. The human runs `at-spec approve`, which is not an Agent Command. An approved ADR is changed only through `at-spec supersede`. This is a convention: add no test or lint rule that enforces it.

## Checks

No Java changes and no new tests. Before finish:
- `at-spec lint` and `at-doc lint` (the whole Workspace) report no issue.
- A search finds no link to architecture/adr outside closed tickets, done Task files and docs/.
- Every relative link in the edited files resolves. Check this with an ad-hoc script that is not committed.
- `mvn verify` is green.
Name in the finish summary the files whose links changed.

## History

- 2026-11-11T13:57:59.337450900Z agent:meta — created
- 2026-11-12T09:19:57.476864800Z agent:meta — updated depends-on, description
- 2026-11-12T11:27:11.271522100Z agent:meta — updated template
- 2026-11-12T11:28:14.306364600Z agent:meta — updated outputs
- 2026-11-12T12:24:52.465089400Z agent:coder — updated review
- 2026-11-17T09:25:30.493790Z agent:meta — updated outputs
- 2026-11-17T11:30:04.804622000Z agent:meta — updated title, description, inputs, outputs
- 2026-11-17T11:30:17.380303700Z agent:meta — updated title, description, inputs, outputs
- 2026-11-17T11:30:26.444367500Z agent:meta — updated title, description, inputs, outputs
- 2026-11-17T12:34:03.734940400Z agent:coder [open → in-progress] — started
- 2026-11-17T12:34:10.268928100Z agent:coder — Imported architecture/adr with at-spec import: ADR-0001 to ADR-0006 in docs/adr/, revision 1, approved; deleted architecture/adr/.
- 2026-11-17T12:35:55.554456100Z agent:coder — Updated the ADR links in CLAUDE.md, tools/CLAUDE.md, VISION, README, map and phase-1/2/3; docs/adr/ named as the ADRs' place in CLAUDE.md, README, VISION and map; architecture/CLAUDE.md describes the at-spec workflow.
- 2026-11-17T12:35:56.671230500Z agent:coder — Checks: at-spec lint and at-doc lint clean, no active file links architecture/adr, all relative links in the edited files and docs/adr resolve, mvn verify green.
- 2026-11-17T12:35:58.149502700Z agent:coder [in-progress → in-review] — finished: Imported ADR-0001 to ADR-0006 into docs/adr/, deleted architecture/adr/, moved the links in CLAUDE.md, tools/CLAUDE.md, architecture/VISION.md, architecture/README.md, map.md and the phase-1/2/3 files, and replaced the hand-written ADR convention in architecture/CLAUDE.md; reviewers should check README's layout tree and the new convention's wording.; waiting for review
- 2026-11-17T12:42:59.392035000Z human:tsbo [in-review → done] — approved in REVIEW-0016
