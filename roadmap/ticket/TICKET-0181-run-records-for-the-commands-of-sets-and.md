---
id: TICKET-01MB0P7KQW8H9EVDHG0W5J0DY7
handle: TICKET-0181
type: ticket
title: Run records for the commands of Sets and Loops
status: resolved
revision: 3
created: 2026-12-29T10:41:13.472970887Z
updated: 2026-12-30T19:27:25.016328115Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: T-01M9TAPBBQMZTD3VMY6QWNWQT2
    rel: derives-from
    handle: T-0135
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: amends
    handle: TICKET-0012
kind: grilling
gist: 'no Run record for the commands of Sets and Loops: the History is enough, a
  Loop records its filter command with the items kept and skipped, and the unused
  fields leave the Run schema'
resolved: 2026-12-30T19:27:25.010742599Z
---
# Run records for the commands of Sets and Loops

## Question

Finding 10 of the [P6 review](../../architecture/roadmap/reviews/phase-6-review.md), deferred to P7; to be decided in Detail P7, whose loop runs these commands unattended.

[Sets and iteration](TICKET-0012-sets-and-iteration.md) items 5 and 6 give a Set production a Run record, and [VISION](../../architecture/VISION.md) says every shell command is "made traceable through Run records". As built, `at-task` runs the commands of Sets and Loops itself ([prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) item 6, which does not mention the record), and neither has one: a Set generator's command, exit code and output hash are in the Set's History, a Loop filter's command only in the Loop's definition. `types/run.schema.json` keeps fields nothing writes: `generator`, `output-hash` ("For a Set production") and `changed-files`, and "undeclared writes" as the example of `warnings`; [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md) item 6 dropped the changed files and that warning. The risk 0012 accepts for commands nobody reviews rests on each one being recorded in full. Decide:

1. Do a Set production and a Loop filter get a Run record, or is the History enough?
2. With a Run record: who writes it, since `at-prompt-runner` owns the Run records and `at-task` runs these commands, and which of the schema's fields does it use?
3. With the History: what does a Loop filter record there, and how do 0012, VISION and the schema (`generator`, `output-hash`) change to say so?
4. Either way: do `changed-files` and the example of `warnings` leave the schema?

## Resolution

Decided with the human on 2026-12-30 in the Detailing of P7 (T-0136, its Clarifications hold the questions); built in P7. Amends [Sets and iteration](TICKET-0012-sets-and-iteration.md) (items 5 and 6).

1. Neither a Set production nor a Loop filter gets a Run record: the History is the record, and `at-prompt-runner` stays the only writer of Run records.
2. A Set's History has the command, exit code and output hash, as today. A Loop's History records its filter command and how many items it kept and skipped when it is expanded.
3. `generator`, `output-hash` and `changed-files` leave `types/run.schema.json`, and the example of `warnings` ("undeclared writes") is replaced by one that occurs.
4. [VISION](../../architecture/VISION.md) says that a Run record or the History makes a shell command traceable.

## History

- 2026-12-29T10:41:13.408860647Z r1 agent:meta ticket create content — created
- 2026-12-30T19:27:23.744560923Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-30T19:27:25.011464879Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
