---
id: TICKET-01MAQB14Q1GM3BCR7ZR0HXG5G2
handle: TICKET-0164
type: ticket
title: The Run in the Agent's environment
status: resolved
revision: 3
created: 2026-12-25T19:32:17.252904684Z
updated: 2026-12-25T19:32:19.605144881Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: amends
    handle: TICKET-0137
  - id: TICKET-01M90K8ZRRQ2W5H2KCAWPWX59Q
    rel: amends
    handle: TICKET-0141
kind: grilling
gist: 'The Run in the Agent''s environment: --run falls back to common.run, which
  the prompt-runner sets as AGENT_TOOLS_COMMON_RUN, on writes made in a Run; not on
  commands that start or release one.'
resolved: 2026-12-25T19:32:19.596991241Z
---
# The Run in the Agent's environment

## Question

The prompt-runner starts an Agent whose writes must name their Run, so that they do not make the Task's own Preflight Pin stale. The commands take --run, but no Prompt tells the Agent to pass it and no Tool reads it from the environment. How does the Run reach the Agent's commands? Raised in the Preflight of T-0126.

## Resolution

Decided with the human on 2026-12-25 in the Preflight of T-0126; built in T-0126. Fills a gap in [A Task's own writes and its Preflight Pin](TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) and [A Run on at-doc writes](TICKET-0141-a-run-on-at-doc-writes.md), which let a write name its Run with `--run` but leave open how an Agent started by the prompt-runner comes to name it.

1. **The key `common.run`** names the Run a command belongs to. The prompt-runner sets it for the Agent's process as `AGENT_TOOLS_COMMON_RUN`; nobody writes it into a config file.
2. **`--run` falls back to it** on every write that records the Run it is made in: `at-doc`'s writes, `at-task consult`, and `at-roadmap`'s `claim`, `ticket create`, `ticket update` and the other ticket commands taking the claiming Run. An explicit `--run` wins.
3. **Not on commands that start or release a Run**: `at-task start`, `next --claim` and `release`, and `at-roadmap`'s `next --claim` and `release`. They take only what they are given, so an Agent that starts another Run does not start it under its own.

## History

- 2026-12-25T19:32:17.210389176Z r1 agent:coder ticket create content — created
- 2026-12-25T19:32:18.403362883Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-25T19:32:19.599490774Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
