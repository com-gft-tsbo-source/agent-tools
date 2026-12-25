---
id: TICKET-01MAQN9PJB95ETHDVTSJDET4QQ
handle: TICKET-0168
type: ticket
title: The Lease of a ticket Run
status: resolved
revision: 3
created: 2026-12-25T22:31:43.439253693Z
updated: 2026-12-25T22:32:07.290407643Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: amends
    handle: TICKET-0059
kind: grilling
gist: '`at-roadmap claim --lease-minutes <n>` makes a claim''s Lease last at least
  n minutes, never less than its kind''s length; the prompt-runner passes its timeout
  plus 10; `log` never shortens a Lease.'
resolved: 2026-12-25T22:32:07.281879629Z
---
# The Lease of a ticket Run

## Question

at-roadmap claim gives every claim the Lease of its kind (120 or 240 minutes), whatever the timeout of the Run that claims, so a long headless ticket Run can lose its ticket while it works; and log sets the Lease to now plus the kind's length, which could shorten a longer one. How long is the Lease of a ticket the prompt-runner claims? Raised in the Preflight of T-0128.

## Resolution

Decided with the human on 2026-12-25 in the Preflight of T-0128; built in T-0128. Amends [The roadmap contract](TICKET-0059-the-roadmap-contract.md) item 13, as [Detailing the Runs of at-prompt-runner](TICKET-0165-detailing-the-runs-of-at-prompt-runner.md) item 1 does for `at-task start`.

1. **`at-roadmap claim` takes an optional `--lease-minutes`**: the Lease then lasts that long, but never less than the length of the ticket's kind (`roadmap.lease-minutes.<kind>`). Without it, the kind's length applies as before.
2. **The prompt-runner passes its timeout**, rounded up to minutes, plus 10, for a headless ticket Run. An interactive one has no timeout and passes nothing: it keeps its claim by logging each round.
3. **`log` never shortens a Lease**: it sets it to now plus the kind's length, unless it already runs longer.

## History

- 2026-12-25T22:31:43.393252591Z r1 agent:coder ticket create content — created
- 2026-12-25T22:32:06.083040828Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-25T22:32:07.284351250Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
