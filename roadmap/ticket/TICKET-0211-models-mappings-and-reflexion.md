---
id: TICKET-01MB6B0HCDCPWZCXXSXK4Q7X8T
handle: TICKET-0211
type: ticket
title: Models, mappings and reflexion
status: resolved
revision: 3
created: 2026-12-31T15:20:33.937649471Z
updated: 2026-12-31T15:20:36.196932018Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY4ACMP9QQVJ64GYKDZ
    rel: derives-from
    handle: TICKET-0016
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: derives-from
    handle: TICKET-0018
kind: grilling
gist: Models and mappings in frontmatter, one `rule` Document per rule; `at-reflexion`
  compares Fact relations with the model through the mapping, writes a pinned `reflexion`
  Document, counts divergences explained in the model apart, checks convergence by
  exit code and draws the model
resolved: 2026-12-31T15:20:36.192331691Z
---
# Models, mappings and reflexion

## Question

Where do high-level models and mappings keep their content, what does the reflexion Tool compare and write, where are tolerated divergences explained, when has a comparison converged, and what are the Document Types `model`, `mapping`, `reflexion`, `view`, `rule` and `glossary`?

## Resolution

Grilled with the human on 2026-12-31 in the Detailing of P8 (T-0171, its Clarifications hold the questions). Builds on [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md) and [Source inventory facts](TICKET-0018-source-inventory-facts.md). New terms: High-level Model, Mapping, Reflexion Report, View, Business Rule. Built in P8; the Prompts come in P12.

**The Document Types**

1. **Content in frontmatter**: elements, relations and mapping patterns are structured frontmatter, as the `items` of a Finding are, with the body for prose only, so that the Tool reads them without parsing text. Evidence Anchors and confidence use the existing extension points.
2. **`model`**: one type for technical, domain and target models, told apart by a field.
3. **`mapping`** belongs to one model and maps Fact patterns to its elements. Its Handle prefix is `MAPPING`, since `MAP` is the Roadmap's.
4. **`rule`**: one Document per business rule, so that a spec can cite it and it can be superseded alone. Reviewing hundreds of them is P12's topic. **`glossary`**: one Document per scope with many terms.
5. **`view`** ships with a body skeleton and a ref to its model.

**The Tool**

6. **`at-reflexion`** is a Tool of its own. It reads Facts through `at-facts` and Documents through `at-doc`, and writes each result as a `reflexion` Document: written once, never edited, without Review, pinning the model, the mapping and the Scan it used. The human approves models and explained divergences, not reports.
7. **What is compared**: every Fact relation between two mapped entities counts as an arrow between their model elements. An entity belongs to at most one element, the first matching entry of the mapping; a symbol without a match of its own takes its file's element. Relations inside one element are ignored. A model relation may name the relation kinds it expects; without them any kind counts.
8. **Legacy Source and Target Source**: one Scan covers both roots. Each mapping has `covers`, a list of path globs, and only files inside it count as unmapped.
9. **Explained divergences** go into the model, as a list `explained` with the two elements, the verdict and a reason, so the approval of the model covers them. The report counts them separately.
10. **Converged** means that no unexplained divergence or absence is left. A command checks it by exit code, for a Loop's `until`. Drafts can be compared too, since models change while iterating.
11. **`at-reflexion diagram <model>`** prints the model as Mermaid, optionally with the verdicts of a report. The Prompt that writes Views comes in P12.

## History

- 2026-12-31T15:20:33.888213541Z r1 agent:meta ticket create content — created
- 2026-12-31T15:20:35.040589793Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-31T15:20:36.192773507Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
