---
id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
handle: TICKET-0047
type: ticket
title: The Build Roadmap as Documents
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY12T1RV7Y4Z3GGV95S
    rel: depends-on
    handle: TICKET-0010
  - id: TICKET-01M8EGSPY4ACMP9QQVJ64GYKDZ
    rel: depends-on
    handle: TICKET-0016
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPYCMMACGB23PARJZ2N6
    rel: depends-on
    handle: TICKET-0045
kind: grilling
gist: not on `at-task`/`at-doc` but a `roadmap` Tool (`at-roadmap`) with its own store,
  reusing code through `common`; wayfinder's vocabulary (ticket type `task` → `errand`);
  tickets resolve in place, Decisions so far generated, `amends`; several chained
  Roadmaps per Workspace; the Destination is approved ADRs/specs plus the Transformation
  Plan, detailed Group by Group; new phase P2b.
resolved: 2026-11-27T12:48:31.611483500Z
---
# The Build Roadmap as Documents

## Question

Should the Build Roadmap's decision tickets, its map and its phase files be managed with the framework's own Tools instead of as hand-kept Wayfinder Markdown in `architecture/roadmap/`?

Today `architecture/` holds no Documents by design (README). The tickets refer to each other and to ADRs by path, so a move breaks them: after [Moving the ADRs into docs/](TICKET-0045-moving-the-adrs-into-docs.md), the closed tickets point to ADR files that no longer exist. The map's "Decisions so far" is an index kept by hand. And the phase files overlap with the framework's Transformation Plan (Groups = P2–P6, [Self-hosting Workspace](TICKET-0010-self-hosting-workspace.md)), which T-0009 writes into `docs/`.

What the doc store offers: Handles, references by Handle that `lint` checks, `list`/`find` that could generate the map's index, a lifecycle. What it lacks:

- **A type for decisions**: no `decision` (or `ticket`) type with a Question/Resolution skeleton; open/closed would have to map onto draft/approved.
- **Amendments**: the reference relations are `derives-from`, `implements`, `supersedes`, `reviews`, `depends-on` ([Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md)). An amendment changes part of a decision that stays valid, which is not a supersede. And an approved Document is frozen, so the "Amended by" note at the top of a Resolution cannot be written; it would have to be computed from the references.
- **The phase files**: absorbed into the Transformation Plan, kept beside it, or generated from it.
- **The Wayfinder skill** reads and writes the Markdown files directly; it would have to change or give way to the Tools.
- **Migration**: the 47 existing tickets, their links and the map's history notes; when, and whether closed tickets move at all.

`VISION.md` and `README.md` stay hand-written narrative either way. Decide together with detailing T-0009, where the overlap of phase files and Transformation Plan comes to a head.

## Resolution

> Amended by [Detailing P2b](TICKET-0076-detailing-p2b.md): this repository's Roadmap migrates into the `roadmap` store in P2b, through a generic `at-roadmap import`, the old files deleted only behind a gate (item 17).

> Amended by [The roadmap contract](TICKET-0059-the-roadmap-contract.md): a fourth end state `withdrawn` for obsolete tickets (item 6); Out of scope is kept by hand, with one generated line per ruled-out ticket (item 8); `log` renews the Lease (item 11); a ticket names its Map with a `part-of` ref, exactly one and first in `refs`.

> Amended by [The framework's Transformation Plan](TICKET-0069-the-framework-s-transformation-plan.md): the phases are the Groups of the self-hosting Transformation Plan already now (item 5), as an outline that links each phase file; the phase files stay the authority until the migration of item 17.

Grilled with the human on 2026-11-19, starting from the question whether the wayfinder skill could run on `at-task`/`at-doc`. Mapping tickets onto Tasks works technically but mixes deciding with implementing: the Orchestrator's `next` would hand a grilling ticket to an Agent, and a disabled Group hides the frontier. Instead the framework gets a Tool of its own for deciding. Amends [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) (the generic Document store moves to `common`), [Moving the ADRs into docs/](TICKET-0045-moving-the-adrs-into-docs.md) (tickets reference ADRs by Handle) and the outlines of P3 and P5. HITL inside `at-task` was decided in the same session as its own ticket, [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md). Terms added to and renamed in `CONTEXT.md`. No ADR yet; one follows with [The roadmap contract](TICKET-0059-the-roadmap-contract.md).

1. **Three roles**: the `roadmap` Tool builds the architecture of a Transformation; `at-task`, `at-doc` and their Frontends implement it; `prompt-runner` executes it and handles the interaction with the human.
2. **Own store**: Roadmaps live in their own directory (`roadmap/`) with their own index (`.agent-tools/index/roadmap.json`) and their own Document Types; `at-task` and `at-doc` never see them. A ticket may reference ADRs, specs, the Transformation Plan, Groups and Tasks, read-only through the owning Tool's contract ([ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)); the Roadmap never writes `docs/` or the Task List.
3. **Reuse through `common`**: a Tool still never imports another Tool's code. The parts both need (generic Document store, derived states and readiness, Run and Lease, graph) move into `common` first: [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md).
4. **Executables**: the Tool is `roadmap` ([ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)), exposed as the generic `at-roadmap`. No Frontends at first; `at-map` and `at-ticket` follow the criterion of [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md) and the outcome of [Specialised Executables for Agents](TICKET-0056-specialised-executables-for-agents.md).
5. **Vocabulary**: the wayfinder skill's terms are taken over: Roadmap, Map, Destination, Ticket, Frontier, Fog of war (Not yet specified), Out of scope, Claim, Resolve. The ticket types are `research`, `prototype`, `grilling` and **`errand`** (wayfinder's `task`, renamed because Task is taken; the tracker doc maps the label `wayfinder:task` to it). "Build Roadmap" is dropped as a term: this repository's plan is the Roadmap of the Self-hosting Workspace. "Phase" is no longer reserved; phases become Groups of the self-hosting Transformation Plan when the Build Roadmap migrates.
6. **Documents and lifecycle**: Map and tickets are Documents. A ticket goes `open` → `claimed` → `resolved` | `out-of-scope`; blocked and frontier are derived, never stored. The answer is a `## Resolution` section in the ticket itself, frozen once resolved, with a short `gist` field. A decision that has to be an ADR is written with `at-doc` into `docs/` and referenced from the ticket.
7. **Handles and references**: one Handle namespace per Workspace (one TypeRegistry, prefixes reserved Workspace-wide), one index per store. `lint` resolves references into other stores through the owning Tool's contract.
8. **The Map**: Destination, Notes, Not yet specified and Out of scope are kept by hand; Decisions so far is generated on read from the resolved tickets (title, `gist`, link); frontier and graph are commands.
9. **Amendments**: a new relation `amends` (Type Extension per [Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md)). "Amended by" is computed from the back-references on `show`, never written into the frozen ticket. Superseding stays for complete replacement.
10. **HITL or AFK** follows from the type: `research` is AFK, `prototype` and `grilling` are HITL, an `errand` carries `driver: agent | human`.
11. **Claiming**: Run and Lease semantics from `common`, as in `at-task` (`claim --run`, Lease, `recover`), the Lease length configurable per ticket type. The Tool enforces one claimed ticket per Run, `research` excepted.
12. **Several Roadmaps per Workspace**, each with exactly one Destination, chained where needed (e.g. "Analysis" before "Target architecture"). A ticket may be blocked by a ticket, in any Roadmap, or by a Map; a Map counts as closed once `reached`. `reach` is a human command: a Destination is a judgement, not the sum of closed tickets, and may be reached with fog left. There is no Map-level block.
13. **Handover**: the Destination of an architecture Roadmap is approved ADRs and specs plus an approved Transformation Plan in `docs/`. The Plan's Groups are the outline (rolling wave): before a Group starts, a "Detail Group N" ticket resolves its open decisions and references everything known about it (tickets, ADRs, specs, Findings); the implementing side then derives the Tasks. The Map of such a Roadmap lives as long as the Transformation.
14. **Analysis**: deciding what to analyse and how is Roadmap work (research tickets, or a Roadmap of its own for a large codebase); running the analysis at scale (Loops, Findings, Facts) stays in `at-task`. A ticket waiting on that work is an `errand`.
15. **Feedback from implementation**: a decision that surfaces while implementing goes through the Blocker protocol: the Blocker names a new Roadmap ticket, and prompt-runner (or the human) bridges the two; the Tools stay unaware of each other's state.
16. **Placement**: a new phase directly after P2 ([phase-2b-roadmap.md](../../architecture/roadmap/phase-2b-roadmap.md)): the move into `common`, the `roadmap` Tool, then [A tracker doc for the wayfinder skill](TICKET-0060-a-tracker-doc-for-the-wayfinder-skill.md) so the skill works on it in Claude Code before prompt-runner exists. [Re-scoping P3 and P5 to the Roadmap](TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) moves `author/target-adr` and the Meta-Agents' plan development over.
17. **Left open**: migrating this repository's own Roadmap (56 tickets, the Map's history) into the `roadmap` store stays in the fog, decided once the Tool exists.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.612000100Z r1 agent:author — imported
