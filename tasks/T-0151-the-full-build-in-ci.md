---
id: T-01MB1SP1F40846T2ETN6YKYZDT
handle: T-0151
type: task
title: The full build in CI
status: draft
revision: 2
created: 2026-12-29T21:00:46.441830497Z
updated: 2026-12-29T21:01:07.668532378Z
author: agent:meta
refs:
  - id: T-01MB1PMQDNV3HF9HXTXHEN3A7B
    rel: depends-on
    handle: T-0150
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: rules
    glob: roadmap/ticket/TICKET-0194-*.md
outputs:
  - path: .github/workflows/verify.yml
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
order: 145.5
---
Run the full `mvn verify` in CI on every PR and on `main`, and put the rules that rely on it in force. The rules are [Building and testing while working on a Task](roadmap/ticket/TICKET-0194-building-and-testing-while-working-on-a.md) (input `rules`), items 2 to 4.

- **The workflow** `.github/workflows/verify.yml`: GitHub Actions on Linux, Java 21, the full `mvn verify` on each PR to `main` and each push to `main`, read-only permissions, the Maven repository cached. A failing build keeps the surefire reports as an artifact. The Whitelist check of the build stays in force. No secret is needed.
- **The rules**: items 2 and 3 go into `tools/CLAUDE.md` beside item 1, which is there already, and into the working rules of the Group `p6b` (`at-task group update`), whose "green before you start" they replace.

Outside its scope: Windows, a faster build (the next Task), and the repository settings. Making the check required for a merge is the human's step: name it in the finish summary.

Tests: no Java test. The workflow has run green on this Task's branch; since it only starts with a push, ask the human before the first push. A PR with a failing test must show red: show it once on a throwaway commit that never reaches `main`, or say in the finish summary why not.

## History

- 2026-12-29T21:00:46.382898623Z r1 agent:meta create content — created
- 2026-12-29T21:01:07.667225358Z r2 agent:meta move lifecycle — moved before T-0146
