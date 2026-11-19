---
id: T-01M7SMB03W7P3TXHP5M6XXWYFX
handle: T-0028
type: task
title: Keep the key order of refs and inputs that the Tools write
status: done
revision: 9
created: 2026-11-19T10:06:20.813894600Z
updated: 2026-11-19T11:26:33.676670400Z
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
vars:
  project: agent-tools
  kind: creation
  phase: P2
rework: 0
attempts: 1
blockers:
  - id: B1
    question: 'finish refuses because the output tasks/T-0010-p2-review.md has not
      changed: commit 8ffabfc (Plan T-0028) had already put id before rel in all its
      refs, so there is nothing to restore. Everything else is done and mvn verify
      is green. Recommendation: drop T-0010 from the Task''s outputs (at-task update)
      and let me finish again. Alternative: keep it and accept that this output was
      met before the start.'
    raised-by: agent:coder
    raised: 2026-11-19T11:09:13.159067700Z
    answer: 'The human agreed: drop tasks/T-0010-p2-review.md from the outputs, then
      finish again.'
    resolved-by: agent:coder
    resolved: 2026-11-19T11:14:41.536789000Z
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
- 2026-11-19T11:03:59.807402600Z agent:coder [open → in-progress] — started
- 2026-11-19T11:07:58.686998900Z agent:coder — Codec writes refs/inputs/outputs keys in fixed order; call sites in Planning, Iteration (incl. vars.loop), Transitions, Lifecycle build ordered maps; tests red then green
- 2026-11-19T11:09:04.598950400Z agent:coder — Restored id before rel in T-0002, T-0015, T-0016, T-0019, T-0023, T-0027 (T-0010 already fixed in 8ffabfc; docs/ clean); at-task show, at-task lint and at-doc lint unchanged
- 2026-11-19T11:09:06.370607100Z agent:coder [in-progress → open] — failed run: The output tasks/T-0010-p2-review.md has not changed since the Task's first start.
- 2026-11-19T11:09:13.159067700Z agent:coder — blocker raised: finish refuses because the output tasks/T-0010-p2-review.md has not changed: commit 8ffabfc (Plan T-0028) had already put id before rel in all its refs, so there is nothing to restore. Everything else is done and mvn verify is green. Recommendation: drop T-0010 from the Task's outputs (at-task update) and let me finish again. Alternative: keep it and accept that this output was met before the start.
- 2026-11-19T11:14:41.536789000Z agent:coder — blocker B1 resolved: The human agreed: drop tasks/T-0010-p2-review.md from the outputs, then finish again.
- 2026-11-19T11:14:50.526585300Z agent:coder — updated outputs
- 2026-11-19T11:14:52.490083400Z agent:coder [open → in-progress] — started
- 2026-11-19T11:14:59.343928400Z agent:coder [in-progress → in-review] — finished: The codec writes refs (id, rel, name) and inputs/outputs (name, id, path, glob, type, kind, mode, min-status, then the rest) in a fixed key order, the call sites in Planning, Iteration (also the vars.loop map an Instance Task stores), Transitions and the doc Lifecycle build ordered maps through the new Entry.ordered, and six Task files have id before rel again; for the reviewer: no other Map.of reaches a file (TypeRegistry's x-rels map is printed only), T-0010 needed no change since 8ffabfc restored it (dropped from the outputs with the human), and the inputs of T-0008 and T-0009 are written glob before name, so their next write will reorder them; waiting for review
- 2026-11-19T11:26:33.676670400Z human:tsbo [in-review → done] — approved in REVIEW-0022
