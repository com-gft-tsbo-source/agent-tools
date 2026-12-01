---
id: T-01M8RTY9YZF3PPXXGBG8NGQTQ3
handle: T-0063
type: task
title: Fix the import source path and the review submit hint
status: done
revision: 4
created: 2026-12-01T12:58:12.339858300Z
updated: 2026-12-01T13:28:06.877638600Z
author: agent:meta
refs:
  - id: T-01M841Q4AASJHCHGG6QWCC6QE9
    rel: depends-on
    handle: T-0048
group: p2b
role: coder
template: work-on-task
inputs:
  - name: this
    glob: roadmap/ticket/TICKET-0118-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2b-review.md
  - name: roadmap-import
    glob: roadmap/ticket/TICKET-0099-*.md
  - name: wayfinder-import
    glob: roadmap/ticket/TICKET-0100-*.md
  - name: pins
    glob: roadmap/ticket/TICKET-0083-*.md
  - name: pin-check
    glob: roadmap/ticket/TICKET-0086-*.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/wayfinder/src/main/java/com/gft/tsbo/agenttools/wayfinder/usecase/ImportChart.java
  - path: tools/wayfinder/src/main/resources/openapi.yaml
  - path: tools/wayfinder/src/test/java/com/gft/tsbo/agenttools/wayfinder/ImportCliTest.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/TaskCliTest.java
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Fix findings 3 and 4 of the [P2b review](architecture/roadmap/reviews/phase-2b-review.md), as [Detailing the P2b closing](roadmap/ticket/TICKET-0118-detailing-the-p2b-closing.md) item 3 decides (input `this`).

1. **The import source** (finding 3): `at-wayfinder import` names every source relative to the Workspace root when the file lies in it, else as an absolute path, written with `/` on every OS (on Windows e.g. `C:/Users/…/chart/map.md`). Today `Source.key` (`ImportChart.java:81`) is relative to the caller's working directory, so a run from the repo with `--workspace ws2` writes "imported from ../../AppData/…". Change `Source.key` itself, so every place that reports a source follows: the History line "imported from …" of the Map and of each ticket, the response's `source` (map and tickets), `warnings[].source`, the violation lines ("… is taken by <source>", "<source>: …") and the `--dry-run` view. `ImportChart.java:358` resolves the moved file from `Source.path`, no longer from the key against the working directory. The `map` argument stays relative to the working directory (it is input). In `tools/wayfinder/src/main/resources/openapi.yaml`: the response description (line 88) reads "sources relative to the Workspace root when the file lies in it, else absolute" instead of "sources to the working directory"; the hard line break in `import --help` ("…NNN-slug.md" / "with id …") goes. Test first in wayfinder's `ImportCliTest`: an import run with `--workspace` from a working directory outside the Workspace, once with the chart inside the Workspace (History and response `source` relative to the Workspace root) and once with the chart outside it (absolute, compared with the file's absolute normalized path written with `/`).
2. **The review submit hint** (finding 4): `at-task review submit` on a draft report today answers "R is a draft; submit it first: at-doc submit R --revision n" (`Transitions.java:523`); `at-doc submit` skips the Pin check that [Pinning what a ref was read at](roadmap/ticket/TICKET-0083-pinning-what-a-ref-was-read-at.md) and [Detailing the review submit Pin check](roadmap/ticket/TICKET-0086-detailing-the-review-submit-pin-check.md) place before the submit. The hint becomes "R is a draft; submit it first: at-review submit R --revision n" (`at-review submit` takes `--revision`). The Javadoc of `checkSubmitted` (lines 512–516, "names at-doc submit, the Agents' generic path …") gives this reason instead: only `at-review submit` checks the Pin before it submits. Test first in `TaskCliTest`: the two assertions on the hint (lines 270 and 326) expect the new wording. In `at-review create --help` (`tools/doc/src/main/resources/openapi.yaml`, line 566) "Writes a reviews ref to the Task (as given)" becomes "Writes a reviews ref to the Task, pinned at the revision it read".

Nothing else changes. Branch `p2b/review-fixes`.

## History

- 2026-12-01T12:58:12.298932100Z r1 agent:meta — created
- 2026-12-01T13:09:10.463621900Z r2 agent:meta — updated description
- 2026-12-01T13:12:58.225811900Z r3 agent:coder [open → in-progress] — started
- 2026-12-01T13:15:30.072764800Z agent:coder — Tests first: ImportCliTest$Sources (inside/outside the Workspace, run with --workspace from outside) and the hint wording in TaskCliTest and ReviewExecutableCliTest; then ImportChart.Source.key relative to the Workspace root or absolute, rebaseGists from Source.path, the contract texts of wayfinder, doc and task, the hint and its Javadoc in Transitions.
- 2026-12-01T13:28:03.677548900Z agent:coder — mvn verify green; --format md and --help checked end to end (import from outside the Workspace, inside relative, outside absolute).
- 2026-12-01T13:28:06.874343200Z r4 agent:coder [in-progress → done] — finished: at-wayfinder import names sources relative to the Workspace or absolute, and at-task review submit's draft hint names at-review submit; beyond the outputs see ReviewExecutableCliTest (renamed test, new wording), task/openapi.yaml's review submit help and the reflowed import --help paragraph; branch stacked on p2b/plan-review-fixes (PR 150).
