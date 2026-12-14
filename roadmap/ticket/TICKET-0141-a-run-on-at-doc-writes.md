---
id: TICKET-01M90K8ZRRQ2W5H2KCAWPWX59Q
handle: TICKET-0141
type: ticket
title: A Run on at-doc writes
status: resolved
revision: 3
created: 2026-12-04T13:18:09.204435700Z
updated: 2026-12-14T13:03:40.777718000Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'A Run on at-doc writes: at-doc''s writes take --run into their History line
  and the Preflight Pin checks a Document''s History as a ticket''s; built in P6.'
resolved: 2026-12-14T13:03:40.765979000Z
---
# A Run on at-doc writes

## Question

A change of a pinned Document by one of the Task's own Runs should not make its Preflight Pin stale (TICKET-0137), but at-doc's writes take no --run and the Pin compares Documents by content-revision, not by History. Should at-doc's writes take --run into their History line, and the Pin check a Document's History as it does a ticket's? Raised in the Preflight of T-0091, which covers tickets only; non-blocking.

## Resolution

Decided with the human on 2026-12-14 in the Detailing of P6 (T-0110, its History holds the rounds); built in P6.

1. **`at-doc`'s writes take `--run <RUN>`** and record it in their History line, as `at-roadmap`'s and `at-task`'s do.
2. **The Preflight Pin checks a Document's History as it does a ticket's** ([A Task's own writes and its Preflight Pin](TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md)): a change of an input Document made only by the Task's own Runs moves into the Pin instead of making it stale, a mixed change stays stale. It works on the Pin in `refs` ([Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md)).
3. The prompt-runner passes `--run` to the Agent Commands of a Run, so the provenance comes without the Agent's help.

## History

- 2026-12-04T13:18:09.133208500Z r1 agent:coder ticket create content — created
- 2026-12-14T13:03:39.655020200Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-14T13:03:40.769720300Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
