---
id: TICKET-01MB7244GD8WHQQ9E7PBB5MA5Q
handle: TICKET-0221
type: ticket
title: Facts from the Legacy Toolchain
status: open
revision: 4
created: 2026-12-31T22:04:29.073398107Z
updated: 2026-12-31T22:46:10.237377591Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB7243AYD4W1MG2E15E5VP53
    rel: depends-on
    handle: TICKET-0220
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: amends
    handle: TICKET-0018
  - id: TICKET-01MAZEGEF2PCZXJBRE2G3PY6X6
    rel: amends
    handle: TICKET-0174
  - id: TICKET-01MB6B0E0SBSA9S3X6GXPQJHK7
    rel: amends
    handle: TICKET-0210
kind: grilling
---
# Facts from the Legacy Toolchain

## Question

How do Facts from compilers, linkers and other tools of the Legacy Toolchain get into the Fact Base, reproducibly and beside those of the regex Extractors?

Settled with the human on 2026-12-31 (rounds 1 and 2 in the History of the Map) and not to be asked again:

- They come through external Extractors, whose commands the Agent writes during Tailoring.
- Compiler Facts take precedence for the files and the build configuration they cover. Regex Facts remain for everything else.
- The coverage is recorded, so that "no caller found" is never confused with "not compiled".
- When the toolchain is on another machine, the human runs the command there and brings the output as a file for `ingest`.
- The commands run through `at-toolchain`, in the Toolchain Copy, each declared with its class; the program and its tests are never run ([Building Legacy Source on a copy](TICKET-0222-building-legacy-source-on-a-copy.md)).

Open:

- **Commands**: a new `scan` starts without ingested Facts ([Finding and ingesting Facts](TICKET-0174-finding-and-ingesting-facts.md)). How is an Extractor's command declared, and what runs it again after each `scan`?
- **Precedence**: Facts are replaced per Extractor today. What happens when a compiler and a regex Extractor report the same symbol, with the same id or with different ones?
- **Names**: compilers name symbols by mangled names or signatures, the regex Extractors by Containers and name. How do both lead to the same `symbol` id, and what about overloads and a symbol declared in many files?
- **Calls without one target**: a virtual call has several possible targets, one through a function pointer an unknown one, but a relation is written only when its target is unambiguous. How does the Fact Base show such a call?
- **Coverage**: where are covered files and build configuration recorded, how do `at-facts` and `at-reflexion` show them, and can several configurations stand side by side?
- **Locations**: a Fact needs a file of the Scan. What about system headers, generated code and build products outside the scan roots?
- **Another machine**: how is it noticed that the output belongs to other sources than the current Scan?

Amends [Source inventory facts](TICKET-0018-source-inventory-facts.md), [Finding and ingesting Facts](TICKET-0174-finding-and-ingesting-facts.md) and [Extractors and chunks](TICKET-0210-extractors-and-chunks.md). Rests on [What a Legacy Toolchain reveals about the sources](TICKET-0220-what-a-legacy-toolchain-reveals-about-th.md) and its Research Note. Related: [Tailoring as the first step of a Transformation](TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md), [Building Legacy Source on a copy](TICKET-0222-building-legacy-source-on-a-copy.md).

## History

- 2026-12-31T22:04:29.023383836Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:48.826463906Z r2 agent:wayfinder ticket update content {question, blocked-by, ref} — updated
- 2026-12-31T22:24:55.006539335Z r3 agent:wayfinder ticket update content {question} — updated
- 2026-12-31T22:46:10.232491806Z r4 agent:wayfinder ticket update content {question} — updated
