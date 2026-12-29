---
id: TICKET-01MB0P7KQW8H9EVDHG0W5J0DY7
handle: TICKET-0181
type: ticket
title: Run records for the commands of Sets and Loops
status: open
revision: 1
created: 2026-12-29T10:41:13.472970887Z
updated: 2026-12-29T10:41:13.472970887Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: T-01M9TAPBBQMZTD3VMY6QWNWQT2
    rel: derives-from
    handle: T-0135
kind: grilling
---
# Run records for the commands of Sets and Loops

## Question

Finding 10 of the [P6 review](../../architecture/roadmap/reviews/phase-6-review.md), deferred to P7; to be decided in Detail P7, whose loop runs these commands unattended.

[Sets and iteration](TICKET-0012-sets-and-iteration.md) items 5 and 6 give a Set production a Run record, and [VISION](../../architecture/VISION.md) says every shell command is "made traceable through Run records". As built, `at-task` runs the commands of Sets and Loops itself ([prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) item 6, which does not mention the record), and neither has one: a Set generator's command, exit code and output hash are in the Set's History, a Loop filter's command only in the Loop's definition. `types/run.schema.json` keeps fields nothing writes: `generator`, `output-hash` ("For a Set production") and `changed-files`, and "undeclared writes" as the example of `warnings`; [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md) item 6 dropped the changed files and that warning. The risk 0012 accepts for commands nobody reviews rests on each one being recorded in full. Decide:

1. Do a Set production and a Loop filter get a Run record, or is the History enough?
2. With a Run record: who writes it, since `at-prompt-runner` owns the Run records and `at-task` runs these commands, and which of the schema's fields does it use?
3. With the History: what does a Loop filter record there, and how do 0012, VISION and the schema (`generator`, `output-hash`) change to say so?
4. Either way: do `changed-files` and the example of `warnings` leave the schema?

## History

- 2026-12-29T10:41:13.408860647Z r1 agent:meta ticket create content — created
