# P8 — Analysis-at-scale Tools

**Goal**: the deterministic Tools for reconstructing large legacy codebases: a richer Fact Base, a reflexion Tool, the Document Types for models and mappings, merging Findings, and the Task model for repeating analysis.

Formerly the Tool part of P7 (Analysis at scale), brought forward by [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md); its Prompt Templates, review at scale and the second Test Project are [P12](phase-12-analysis-at-scale.md).

**Scope**: regex Extractors, chunks and `at-facts` in the `facts` Tool of [P6](phase-6-the-new-tools.md); the Tool `reflexion` with its Document Types; `at-doc merge`; repeating Loops, scope and token batching in the Task model; first two small Tasks in `at-task`. The method behind it is in [Legacy Transformation Method](../../research/legacy-transformation-method.md), a planning note, not a decision. Tested with made-up sources and the `stub` adapter; no real Agent runs before [P9](phase-9-prompts-and-running-agents.md).

**Detailed** in [Detailing P8](../../roadmap/ticket/TICKET-0214-detailing-p8.md) (the cut, the order, the Group's rules), with the decisions in [Extractors and chunks](../../roadmap/ticket/TICKET-0210-extractors-and-chunks.md), [Models, mappings and reflexion](../../roadmap/ticket/TICKET-0211-models-mappings-and-reflexion.md), [Merging Findings](../../roadmap/ticket/TICKET-0212-merging-findings.md) and [Repeating Loops, scope and token batching](../../roadmap/ticket/TICKET-0213-repeating-loops-scope-and-token-batching.md). The open tickets given to P8 were decided in the same session: [A Finding Executable](../../roadmap/ticket/TICKET-0055-a-finding-executable.md) (there is none) and [Instance Tasks and their Group's other defaults](../../roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md) (they take them).

**Not in P8**: multi-step link traversal over Documents ([P8b](phase-8b-impact-tools.md)); ranked and semantic search ([P12](phase-12-analysis-at-scale.md)); the Prompts that use these Tools (P12); the templates for the review and the closing of a Group ([P9](phase-9-prompts-and-running-agents.md)), whose procedure the descriptions of the two Tasks hold until then.

## Deliverables

Group `p8` (G-0011), each Task depending on the one before; its first Task is Detail p8 (T-0171), its last are the review (T-0186) and the closing (T-0187). Numbers without a prefix are tickets; 0018 is [Source inventory facts](../../roadmap/ticket/TICKET-0018-source-inventory-facts.md), 0208 [The review and the closing of a Group as special Tasks](../../roadmap/ticket/TICKET-0208-the-review-and-the-closing-of-a-group-as.md).

1. **The review and the closing of a Group in at-task** (T-0172, 0208 items 7, 9 and 10): the Group field `review-and-close`, the warnings of `at-task lint`, `create`, `update` and `lint` as Agent Commands.
2. **Group defaults for a Loop's Instance Tasks** (T-0173, 0159): a Loop's steps take the Group's role, template, review, inputs, labels and the rest.
3. **Regex rules in Extractors** (T-0174, 0210 items 3 and 4): `rules[]` run by `scan`; relations only to an unambiguous target, the others counted.
4. **Extractors for source languages** (T-0175, 0210 items 1 and 2): `symbol`, `defines` and `imports` for Java, Python, JavaScript/TypeScript and C/C++.
5. **Extractors for SQL, endpoints, configuration and entry points** (T-0176, 0210 items 1 and 5): `table`, `endpoint`, `config-key` and `entry-point` with `reads`, `writes` and `wires`.
6. **Chunks** (T-0177, 0210 item 6): large text files split into `chunk` entities.
7. **at-facts** (T-0178, 0018 item 1): `show`, `related` and `diff`, with `find` and `kinds` shared.
8. **Scope on Documents and Groups** (T-0179, 0213 item 3): the optional field `scope` and the filter by it.
9. **Document Types for models and mappings** (T-0180, 0211 items 1 to 5, 8 and 9): `model`, `mapping`, `reflexion`, `view`, `rule` and `glossary`, with their checks in `lint`.
10. **at-reflexion: comparison and report** (T-0181, 0211 items 6 to 9): the new Tool `reflexion` and its `reflexion` Document.
11. **at-reflexion: convergence, differences and diagram** (T-0182, 0211 items 10 and 11): the check by exit code, the difference to the previous report, `diagram`.
12. **Merging Findings** (T-0183, 0212): `at-doc merge` with the `x-merge` rules and its conflicts.
13. **Loops that repeat until a condition holds** (T-0184, 0213 items 1 and 2): `until` and `max-rounds`.
14. **Batching by tokens** (T-0185, 0213 item 4): `batch-tokens`.
15. **Amending tickets in at-task** (T-0190, before T-0176; [Open tickets that amend a Task's inputs](../../roadmap/ticket/TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md) items 1 to 11 and 15): the gate and `at-task triage`, `affected`, the Preflight Pin over amending tickets, the stop in `at-prompt-runner next`.
16. **Declaring what a ticket amends** (T-0191, after T-0190 and before T-0176; the same ticket, items 11 to 13): `--amends-none` in `at-roadmap`, the tickets that amend the same one, the wayfinder skill.

## Done when

1. `at-task lint` warns about a detailed Group without a review or closing and about a wrong order, not about a Group with `review-and-close: none`; an Agent can call `create`, `update` and `lint`.
2. An Instance Task has its Group's defaults for every field a Task takes them for, its step's own fields winning; existing Loops are unchanged.
3. A Workspace's rule file yields entities and relations; relations without exactly one target are not written but counted.
4. The Extractors for Java, Python, JavaScript/TypeScript and C/C++ find the symbols and imports of their fixtures.
5. Tables, endpoints, configuration keys and entry points of their fixtures are found, with who reads, writes and wires them.
6. A large file is covered by chunks without overlap, and a Set is generated from them.
7. `at-facts` shows an entity with its relations, follows relations over several steps and compares two Scans; `at-source-inventory` offers none of the three.
8. Documents and Groups are found by a scope and everything below it; nothing is hidden without the filter.
9. The six Document Types can be created, checked and found; `lint` reports a mapping or an explanation that names an unknown element.
10. `at-reflexion` reports convergences, divergences, absences and unmapped files with the Facts behind them; the same inputs give the same report.
11. The check for convergence answers by exit code, two reports can be compared, and the diagram shows a report's verdicts.
12. `at-doc merge` applies every `x-merge` rule, lists conflicts with their sources, and merges merged Findings again.
13. A Loop with `until` runs round by round, ends when its condition holds and raises a Blocker at `max-rounds`.
14. `batch-tokens` keeps every batch within its budget, except an item that is larger alone.
15. With the `stub` adapter, a Loop in a scratch Workspace repeats model, mapping and comparison until converged.
16. A Scan of a generated codebase with 5000 files finishes; the review records its time and memory.
17. `mvn verify` is green; README, `CONTEXT.md`, VISION and the contracts match the commands and terms.
18. A Task with an input that an undecided ticket amends is not handed out or started before the human has triaged it, in any Interaction Mode and through `at-prompt-runner next` too; the ticket's resolution sends an `open` Task back to its Preflight.
19. A new `grilling` or `prototype` ticket says what it amends, or that it amends nothing; two undecided tickets that amend the same one name each other.

Reviewed as [Reviewing a phase](../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) and [The review and the closing of a Group as special Tasks](../../roadmap/ticket/TICKET-0208-the-review-and-the-closing-of-a-group-as.md) decide: a reviewer Task checks these items into `reviews/phase-8-review.md` and creates the fix Tasks, the human decides the findings, and a closing Task records the outcome here.

**Next**: [P8b](phase-8b-impact-tools.md), the Impact Tools, whose relationship graph can learn from the relation traversal of `at-facts`.
