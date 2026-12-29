# P8 — Analysis-at-scale Tools

**Goal**: the deterministic Tools for reconstructing large legacy codebases: a richer Fact Base, a reflexion Tool, the Document Types for models and mappings, merging Findings, and the Task model for repeating analysis.

Formerly the Tool part of P7 (Analysis at scale), brought forward by [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md); its Prompt Templates, review at scale and the second Test Project are [P12](phase-12-analysis-at-scale.md).

**Scope (outline)**, from [Legacy Transformation Method](../../research/legacy-transformation-method.md):
- **Fact Base**: Extractors for symbols, imports, calls, SQL, configuration wiring, endpoints and entry points (lexical rules, whose `rules[]` format is settled here, and external commands; [Scans and build units](../../roadmap/ticket/TICKET-0172-scans-and-build-units.md) item 8), plus `chunk` entities, all added to the `facts` Tool built in [P6](phase-6-the-new-tools.md) without a format change ([Source inventory facts](../../roadmap/ticket/TICKET-0018-source-inventory-facts.md)). Its second executable `at-facts` ships here: `show`, `related` (relation traversal), `diff` between Scans.
- **Reflexion Tool** (`at-reflexion`): high-level model + mapping + facts → convergences, divergences, absences, unmapped coverage, diff to the previous run; also used for conformance checks of Target Source.
- **Document Types** `model`, `mapping`, `reflexion`, `view`, `rule`, `glossary`, with evidence anchors and confidence on the extension points from [Extensible frontmatter and references](../../roadmap/ticket/TICKET-0016-extensible-frontmatter-and-references.md).
- **Deterministic merging** of structured Findings ([Structured Findings](../../roadmap/ticket/TICKET-0019-structured-findings.md)): grouping by (Finding Kind, key) and per-field `x-merge` rules are fixed; still open: the merge operation (most likely in `at-doc`), the merged output's Document Type and how conflicts are reported. Decide [A Finding Executable](../../roadmap/ticket/TICKET-0055-a-finding-executable.md) here. Queries by scope and covered file exist from P2 ([Document queries](../../roadmap/ticket/TICKET-0017-document-queries.md)); still open: multi-step link traversal and ranked/semantic search over Documents.
- **Task model**: Loops that repeat until a condition holds (reflexion iteration); sub-component scoping of Groups and Documents; token-based batching.

**To add detail**: resolve the Map's "Analysis at scale" fog through new tickets, using [Legacy Transformation Method](../../research/legacy-transformation-method.md) as input, for the Tool side. Decide [Instance Tasks and their Group's other defaults](../../roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md) with the Task model ([P6 review](reviews/phase-6-review.md) finding 11). New terms go into `CONTEXT.md` when settled.

**Next**: [P8b](phase-8b-impact-tools.md), the Impact Tools, whose relationship graph can learn from the relation traversal of `at-facts`.
