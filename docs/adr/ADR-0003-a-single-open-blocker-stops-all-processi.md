---
id: ADR-01M7MR02CT4VN2ZBBEE666Z818
handle: ADR-0003
type: adr
title: A single open Blocker stops all processing
status: approved
revision: 1
created: 2026-11-05T00:00:00.000000000Z
updated: 2026-11-17T12:34:04.826089000Z
author: human:Thomas Brunko
refs: []
---

# A single open Blocker stops all processing

When any Task in a Workspace has an open Blocker, the Agent Commands `next` and `ready` return no Task and exit 10 ("waiting for the human"). They do this even if unrelated Tasks are ready. Agents run sequentially in Planned Order by default, and we want the strongest guarantee that no Agent builds past an unanswered question. An answer often changes assumptions that Tasks which look unrelated also rely on. Stopping costs some throughput; building on a wrong guess costs rework that is hard to see.

## Considered Options

- **Only dependent Tasks wait**: maximises throughput, but relies on every implicit dependency being declared. Lint can only warn about implicit dependencies, not prove that none are missing.
- **Tasks In Review also stop the line**: rejected. Tasks that depend on a Task in review already wait because it isn't `done`, and stopping everything else would make every human review a bottleneck.

## Consequences

- The Orchestrator's stop event and Stop Summary name the Blocker(s) that stopped the line.
- Raising a Blocker is cheap for Agents and is the expected reaction to uncertainty (see `_partials/blocker-protocol`). In return, the human is expected to answer promptly.
- Details: [Task model](../../architecture/roadmap/tickets/007-task-model.md).
