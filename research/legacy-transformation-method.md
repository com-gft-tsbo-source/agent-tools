# Research: Legacy Transformation Method

Used by: [P7 — Analysis at scale](../architecture/roadmap/phase-7-analysis-at-scale.md); extension points prepared by [Extensible frontmatter and references](../architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md), [Document queries](../architecture/roadmap/tickets/017-document-queries.md), [Source inventory facts](../architecture/roadmap/tickets/018-source-inventory-facts.md) and [Structured Findings](../architecture/roadmap/tickets/019-structured-findings.md).
Date: 2026-11-10. Status: planning input, not a decision. Decisions are made in tickets when P7 is detailed.

## Question

How would a process transform a large legacy codebase into a modern architecture and implementation, under these conditions?

- It relies only on the sources.
- It works with big codebases that include several sub-components.
- It works with bad architecture (software developed over a long time by different people, using different paradigms).
- It detects both technical components and business models.
- Its result can be transformed into a different architecture.

Are the framework's Tools suitable, what improvements are needed, and how should the architecture documentation be organised?

## Sources

| Tag | Source |
|---|---|
| [RM] | G. C. Murphy, D. Notkin, K. Sullivan: *Software Reflexion Models: Bridging the Gap between Source and High-Level Models*, FSE '95 — https://www.cs.ubc.ca/~murphy/papers/rm/fse95.html |
| [SEI] | R. Kazman, L. O'Brien, C. Verhoef: *Architecture Reconstruction Guidelines*, CMU/SEI-2001-TR-026 — https://www.sei.cmu.edu/library/architecture-reconstruction-guidelines/ |

Both pages show abstracts only; the method details below are summarised from the papers themselves.

## Summary

- **Small projects**: the current Roadmap of agent-tools is plausibly enough for a small, single-component codebase such as the Test Project. That is not yet proven: P2–P6 are still outlines, and the P3 end-to-end check is the first real test.
- **Large legacy codebases**: the framework's execution core fits the method well. The analysis side is too thin: it lacks a fact base, a reflexion computation, evidence anchors and element-level Document Types.
- **Order of work**: finish the roadmap first, then add the method as an extension phase (P7). Almost all of it is additive. Four extension points, prepared early by tickets 016–019, avoid rework.

## 1. The method

[SEI] supplies the overall process: set goals and questions, extract facts into a repository, fuse views, compose architectural views and recognise patterns, then validate with people who know the system. Reconstruction is interpretive, interactive and iterative.

[RM] supplies the loop inside that process. Someone states a hypothesis: a high-level model of boxes and arrows. A declarative mapping assigns source entities to the boxes. A tool lifts the extracted dependencies through the mapping and compares them with the hypothesis:

| Verdict | Meaning |
|---|---|
| convergence | arrow in hypothesis and code |
| divergence | arrow in code, not in hypothesis |
| absence | arrow in hypothesis, not in code |

The model or the mapping is refined, and the loop repeats. The technique tolerates imprecise source models and partial mappings.

Each side of the framework gets the job it is suited for. Agents state hypotheses and interpret results. Tools extract facts and compute the comparison deterministically. The human approves the models. Bad architecture does not break the method: divergences are findings that get explained and recorded.

"Only the sources" changes one thing compared with [SEI]. There are no runtime traces and no expert interviews; the human reviewer stands in for the expert through Blockers and Reviews. Dynamic wiring (dependency injection, reflection, dynamic SQL, configuration-driven dispatch) has to be inferred from configuration files and code. Every statement therefore carries a confidence level and an evidence anchor.

## 2. Transformation roadmap

Each stage is a Group of the Transformation Plan. G1–G4 run per sub-component as Loops with reduce trees, so only G4's system-wide pass and G6 look across all of them, and they read models and Findings rather than code.

| Group | Purpose | Done by | Output | Human gate |
|---|---|---|---|---|
| G0 Frame | Brief plus reconstruction goals: the questions the as-is architecture must answer for this Transformation | Human, Meta-Agent | Brief with goals, scope, known sub-components | Approve Brief |
| G1 Extract facts | Files, languages, build units, entry points, dependencies, DB schema and SQL, configuration wiring, external interfaces | Command Tasks | Fact Base (JSONL, regenerable, hashed against Legacy Source) | None |
| G2 Partition | Split into sub-components (build boundaries, dependency clusters); split large files into chunks | Tool proposes, Analyst names | Sets of sub-components and chunks | Approve partition |
| G3 Element summaries | Per batch: responsibility, technical role, business concepts, rules, data touched | Analyst (Loop) | Structured Findings | Sampled review |
| G4 Technical reconstruction | Reflexion loop: hypothesise model and mapping, compute, explain divergences, repeat until stable | Analyst, Tool | Module, C&C and deployment views; divergence register | Approve model and explained divergences |
| G5 Business reconstruction | Reflexion on the domain axis: concepts, glossary, bounded contexts, code-to-context mapping; rule catalogue; use cases traced from entry points | Analyst, Tool | Glossary, context map, data model, capability map, rules, behaviour inventory | Approve domain model (business reviewer) |
| G6 Baseline | Fuse views across sub-components, cross-cutting concerns, coverage figures | Analyst, Author, Tool | As-is Architecture Baseline (frozen) | Approve baseline |
| G7 Target and transition | Target options; mapping from as-is to target elements with keep / refactor / rewrite / retire; slices along seams | Author, human decides | Target ADRs, target model, transformation mapping, slice order | Choose option, approve slices |
| G8…Gn Slices | Specs from rules and behaviour inventory; code, tests, review; conformance check of Target Source against the target model | Author, Coder, Reviewer, Tool | Target Source, specs, Review Reports, conformance report | Review gates |
| Close | Traceability from legacy elements to rules, specs and target code | Tool, Author | Traceability report, residual gaps | Accept |

How the stated conditions are met:

| Condition | Mechanism |
|---|---|
| Only the sources | Static facts plus configuration; confidence levels; human as expert |
| Big codebases, sub-components | Per-sub-component Loops, chunking, reduce trees; cross-cutting work reads models, not code |
| Bad architecture | Partial mappings allowed; divergences recorded as as-built facts |
| Technical and business models | Two reflexion axes (G4, G5) over one Fact Base |
| Different target architecture | Transformation mapping (G7); the same reflexion Tool checks Target Source conformance |

## 3. Form of the architecture documentation

Three layers kept strictly apart: generated facts, approved models and mappings, and views rendered from them.

```
<ws>/facts/                          generated, not Documents, regenerable
<ws>/docs/
  brief/                             goals and reconstruction questions
  model/        MODEL-…              high-level models: technical, domain, target
  mapping/      MAP-…                declarative mappings, source patterns → model elements
  reflexion/    RFX-…                Tool output: verdicts and coverage, write-once
  view/         VIEW-…               module · C&C · deployment · data, per sub-component and system-wide
  domain/                            glossary (with legacy synonyms) · context map · capability map
  rule/         RULE-…               one business rule each: statement, anchors, confidence
  analysis/                          behaviour inventory · cross-cutting concepts · divergence register
  adr/                               target decisions · transformation mapping as-is → target
  spec/                              as today
```

1. **One view template** along SEI *Views & Beyond*: a diagram generated from the model (Mermaid via `at-template`), element catalogue, relations, rationale, reflexion status, open questions. Target-side views map onto arc42.
2. **Evidence**: every claim names a source location (path, line range, hash) or the fact or Finding it rests on.
3. **Confidence**: `observed`, `inferred` or `hypothesis`. Only observed or human-confirmed statements may feed specs.
4. **Model and mapping are the truth**; views are rendered from them, so prose cannot drift from the model.
5. **Two frozen baselines**: as-is (G6) and target (G7), changed only by supersede.

## 4. Fit of the framework

The execution core fits: Sets, Loops, Findings and reduce trees for map-reduce over many files; Command Tasks for deterministic extraction; typed refs and freeze-on-approve for baselines; Blockers and Reviews for expert validation; Run records for traceability; generic prompts plus a Brief for codebase-agnostic analysis.

Improvements, most important first:

1. **Fact Base.** Entities (file, symbol, table, endpoint, config key) and relations (imports, calls, reads, writes, wires) as JSONL with a query command, file chunking and a Legacy Source hash. Likely its own Tool, `at-facts`. Open decision under the Whitelist: lexical pattern extractors, external extractor commands via Command Tasks, or both.
2. **Reflexion Tool** (`at-reflexion`): model + mapping + facts → verdicts, unmapped coverage and diff to the previous run. Also gives target conformance checks.
3. **Document Types** `model`, `mapping`, `reflexion`, `view`, `rule`, `glossary`; `analysis` and `spec` alone are too coarse.
4. **Evidence anchors and confidence.** Refs today link only Documents, and Legacy Source is not a Document. Needs an `evidence` kind, linted for stale anchors.
5. **Structured Findings and deterministic reduce** (for example `at-doc aggregate`); LLM reduce only for naming and summarising.
6. **Iterate until stable.** Loops run only over Sets; the reflexion loop needs an `until` condition or a documented re-planning pattern.
7. **Sub-component scoping**: a `scope` attribute on Documents and Groups, or cross-Workspace import; `at-doc` queries by scope and by covered file.
8. **Prompt inventory**: `element-summary`, `hypothesize-model`, `refine-mapping`, `explain-divergences`, `domain-concepts`, `business-rules`, `trace-use-case`, `author/view`, `author/transformation-mapping`, `meta/migration-slices`. `system-overview` must be built bottom-up for large codebases.
9. **Token-based batching**, currently deferred.
10. **Review at scale**: humans review models, mappings, divergences and rules; Findings only by sample.
11. **Behaviour equivalence**: from sources only, the baseline is legacy tests plus the rule catalogue; acceptance specs cite `RULE-…` evidence, and the Brief states the limit.

New terms (Fact Base, High-level Model, Mapping, Reflexion Report, Evidence Anchor, As-is Baseline) go into `CONTEXT.md` once settled.

## 5. Starting small

### Is the current roadmap enough for the Test Project?

Probably yes. The Test Project is a small, single-component CLI with a recent, consistent design and its own tests. One Agent can read it whole, so `system-overview`, `module-analysis` and `behaviour-inventory` work as planned, and a human review of the overview replaces the reflexion loop.

Three caveats:

- It is unproven until P3's end-to-end check runs. Open map items still matter at this size: the facts `at-source-inventory` extracts, default review gates, and how the Test Project is provisioned.
- Success there says little about large legacy systems. It does not exercise Sets and Loops at scale, reduce trees, token batching, partial mappings, divergences or business-model recovery.
- Prompts tuned on one small, clean codebase tend to assume a clean architecture. Keep the P3 analyst prompts minimal and generic.

### Can the method be added afterwards?

Yes. Most of it is new Tools, new Document Types and new prompts, which the design already allows. A few items extend closed tickets; none reverses a decision.

| Addition | Kind | Impact on existing decisions |
|---|---|---|
| `at-facts` / richer inventory | Tool | Additive · P3 open area |
| `at-reflexion` | New Tool | Additive |
| New Document Types | Type catalogue | Additive · catalogue built to grow |
| Prompt templates | Prompt inventory | Additive · Prompt inventory ticket |
| Token batching | Sets | Additive · deferred item |
| Evidence anchors, confidence | Frontmatter, refs | Extends Document identity and types (closed `rel` list) |
| Structured Findings, aggregate | Finding type, `at-doc` | Extends Sets and iteration |
| `until` Loops | Task model | Extends Sets and iteration |
| Sub-component scope | Groups, Documents | Extends Group definitions and variables · open cross-Workspace area |

### Extension points prepared early

The four extension points became tickets on 2026-11-10. Two of them belong to P1, not P2 as first assumed, because P1 builds Document handling and the built-in type schemas.

| Extension point | Ticket | Phase |
|---|---|---|
| Frontmatter schemas allow additional fields; the reference vocabulary can grow (or reserves `evidence`) | [Extensible frontmatter and references](../architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md) | P1 |
| `at-doc` retrieval can query any frontmatter field | [Document queries](../architecture/roadmap/tickets/017-document-queries.md) | P2 |
| `at-source-inventory` writes entity and relation facts as JSONL from day one | [Source inventory facts](../architecture/roadmap/tickets/018-source-inventory-facts.md) | P3 |
| `finding` accepts a per-template schema for structured fields | [Structured Findings](../architecture/roadmap/tickets/019-structured-findings.md) | P1, P3 |

P7 adds the rest. It needs a second, larger Test Project, ideally multi-module with a database and a real domain, to prove the method. Choosing it is a human decision, and Test Project isolation still applies.
