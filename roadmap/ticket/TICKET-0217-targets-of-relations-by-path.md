---
id: TICKET-01MB6XDA04BBSDPNBVV4XJBMG2
handle: TICKET-0217
type: ticket
title: Targets of relations by path
status: resolved
revision: 3
created: 2026-12-31T20:42:06.727475853Z
updated: 2026-12-31T20:42:08.981944009Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB6B0E0SBSA9S3X6GXPQJHK7
    rel: amends
    handle: TICKET-0210
kind: grilling
gist: 'A rule may name a relation''s target by candidate paths: relative ones from
  the file, others upwards and then anywhere if only one path ends that way'
resolved: 2026-12-31T20:42:08.976919676Z
---
# Targets of relations by path

## Question

An import names a file or module, not the kind and name of an entity: a class `Order` may exist in five packages, and a comparison lacks an arrow for every import without a target. How does a rule name such a target, and how is it found without guessing?

## Resolution

Grilled with the human on 2026-12-31 in the Preflight of T-0175 (its Clarification C2). Amends [Extractors and chunks](TICKET-0210-extractors-and-chunks.md) (item 4). Built in P8.

1. **By path**: besides kind and name, a rule may name the end of a relation by one or more candidate paths, tried in order, e.g. `com/acme/Order.java`, for a file or a directory.
2. **A relative candidate** (`./x`, `../x`) is looked for only from the directory of the file read.
3. **Any other** is looked for first upwards, in that directory and in every one above it; the nearest wins. Then anywhere in the Scan: it is found when exactly one path ends that way, and ambiguous when several do.
4. **A name without a directory part** is not looked for anywhere (Python's `import json`, C's `<string.h>`), since a file of the project that happens to have the name of a library would be taken for it. A rule may allow it, as for C's `#include "config.h"`.
5. What is not found or ambiguous is left out and counted, as for a target by kind and name.

## History

- 2026-12-31T20:42:06.677681078Z r1 agent:coder ticket create content — created
- 2026-12-31T20:42:07.854704604Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T20:42:08.977252361Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
