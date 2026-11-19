---
id: T-01M7SMB03W7P3TXHP5M6XXWYFX
handle: T-0028
type: task
title: Keep the key order of refs and inputs that the Tools write
status: open
revision: 1
created: 2026-11-19T10:06:20.813894600Z
updated: 2026-11-19T10:06:20.813894600Z
author: agent:meta
refs: []
group: p2
role: coder
template: work-on-task
review: human
inputs:
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: planning
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Planning.java
  - name: iteration
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Iteration.java
  - name: transitions
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - name: lifecycle
    glob: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Lifecycle.java
  - name: codec
    glob: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/DocumentCodec.java
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/DocumentCodec.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/usecase/DocumentCodecTest.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Planning.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Iteration.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Lifecycle.java
  - path: tasks/T-0010-p2-review.md
vars:
  project: agent-tools
  kind: creation
  phase: P2
rework: 0
attempts: 0
blockers: []
---
Fix the key order of the maps the Tools write into frontmatter. `at-task create` and `at-task update --depends-on` write each `depends-on` ref as `{rel, id}` instead of `{id, rel}`, so an update rewrites every ref of the Task and its diff shows lines that did not change (seen on T-0008, T-0010, T-0027). The cause is `Map.of`, whose iteration order is unspecified, in maps that reach a file. Decided with the human (no ticket, no new term): fix both the call sites and the writer, and restore the files already written.

## Scope

1. **Call sites** (build the maps in order, e.g. `LinkedHashMap` or a small helper next to them; no `Map.of` for a map that is written):
   - `Planning.dependencyRefs` (input planning): the `depends-on` refs of `create` and `update`.
   - `Iteration` (input iteration): an Instance Task's `iteration` field (`loop`, `round`, `vars`) and its `derives-from` and `depends-on` refs.
   - `Transitions.submitReview` (input transitions): the `review` input added on changes requested (`name`, `id`, `min-status`).
   - the doc Tool's `Lifecycle` (input lifecycle): the `supersedes` ref of a successor; `new LinkedHashMap<>(Map.of(...))` keeps the unspecified order.
   Look for further `Map.of` maps that reach a file in `tools/*/src/main` and fix them the same way; name them in the finish summary.
2. **Writer** (input codec): `DocumentCodec.format` writes the keys of each `refs` entry in the order `id`, `rel`, `name`, and of each `inputs` and `outputs` entry in the order `name`, `id`, `path`, `glob`, `type`, `kind`, `mode`, `min-status`, then any other key in its given order. Other frontmatter keeps the order it is given. A file read and written again without changes stays byte for byte the same.
3. **Existing files**: restore `id` before `rel` in every `refs` entry of `tasks/*.md` that has `rel` first (today T-0002, T-0010, T-0015, T-0016, T-0019, T-0023, T-0027; check again), by editing the files, key order only, no other change. Done Tasks included. Check the same in `docs/`. Afterwards `at-task lint` and `at-doc lint` report nothing new and `at-task show` of each file is unchanged.

## Tests

Test-first. `DocumentCodecTest`: refs, inputs and outputs given in a scrambled key order are written in the fixed order; other keys keep theirs; a round trip of a written file is identical. End to end through CliHarness in a scratch Workspace: `at-task create --depends-on` and `update --depends-on` write `id` before `rel` (check the file text, not only the JSON); an update that changes only the title leaves the refs lines untouched; an Instance Task's refs and `iteration` (SetsAndLoopsCliTest); the `review` input after changes requested; `at-doc supersede` writes `id` before `rel`.

## History

- 2026-11-19T10:06:20.786841600Z agent:meta — created
