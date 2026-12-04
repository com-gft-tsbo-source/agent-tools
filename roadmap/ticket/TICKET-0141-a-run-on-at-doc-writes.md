---
id: TICKET-01M90K8ZRRQ2W5H2KCAWPWX59Q
handle: TICKET-0141
type: ticket
title: A Run on at-doc writes
status: open
revision: 1
created: 2026-12-04T13:18:09.204435700Z
updated: 2026-12-04T13:18:09.204435700Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# A Run on at-doc writes

## Question

A change of a pinned Document by one of the Task's own Runs should not make its Preflight Pin stale (TICKET-0137), but at-doc's writes take no --run and the Pin compares Documents by content-revision, not by History. Should at-doc's writes take --run into their History line, and the Pin check a Document's History as it does a ticket's? Raised in the Preflight of T-0091, which covers tickets only; non-blocking.

## History

- 2026-12-04T13:18:09.133208500Z r1 agent:coder ticket create content — created
