---
id: TICKET-01M8EGSPYGG9Q2JWZ5DNSGRH8K
handle: TICKET-0098
type: ticket
title: Detailing the roadmap scope commands
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: depends-on
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYGVX95VFV2PJJF58TP
    rel: depends-on
    handle: TICKET-0084
  - id: TICKET-01M8EGSPYG9EP6DK7V1NKADANG
    rel: depends-on
    handle: TICKET-0097
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: amends
    handle: TICKET-0059
kind: grilling
gist: 'T-0040: `reach` refuses an `agent:` author (exit 5) and a Map with a claimed
  ticket, open tickets returned as `left-open`; `rule-out` from open or claimed, `ticket
  withdraw` from open, both with a required `--reason`; `graph [<MAP>] [--all]` draws
  each Map as a subgraph with a Map node, the seven classes of 059 and stubs outside
  the scope; none of the four is an Agent Command, though Agents may call all but
  `reach`.'
resolved: 2026-11-27T12:48:31.627411800Z
---
# Detailing the roadmap scope commands

## Question

Detailing T-0040, which adds the scoping commands to `at-roadmap`, as [The roadmap contract](TICKET-0059-the-roadmap-contract.md) items 6, 8, 12 and 14 decide. `show` already generates the ruled-out lines (from `gist`, else `reason`), `RoadmapPolicy` already freezes the end states and a `reached` Map, and `Claims` already closes a blocker on them. 059 item 14 refuses `reach` by an Agent "as `approve` is", but `approve` has no author check: it is only not an Agent Command, and the wayfinder skill may call every command ([Detailing the roadmap claiming commands](TICKET-0097-detailing-the-roadmap-claiming-commands.md) item 10). `common.domain.graph` styles nodes only, so a Map subgraph cannot carry `reached`. Open: that refusal, the states `rule-out` and `reach` accept, the flags, what `graph` draws, the History lines, the responses, the tests and the outputs.

## Resolution

Grilled with the human on 2026-11-26. Amends [The roadmap contract](TICKET-0059-the-roadmap-contract.md) (item 6: `reach` is refused while a ticket of the Map is claimed; item 14: `reach` by an Agent is a real author check, since `approve` has none). No new term, no ADR.

1. **Agents and `at-roadmap`**: an Agent uses `at-roadmap` as the wayfinder skill uses its files to write the map and tickets, so it may call every command, `reach` excepted. `x-agent` marks only what a Prompt Template offers; none of the four new commands carries it (084 item 14, 097 item 10).
2. **`reach` refuses an Agent**: an author starting with `agent:` gets exit 5 `rejected` ("reaching a Destination is a human decision"). The check is a small helper on `common`'s `InvocationContext`, with a unit test of its own. Leaving `reach` merely unmarked, as `approve` is, was rejected: an Agent in a wayfinder session could call it. `at-doc approve` keeps its behaviour; giving it the same check is a follow-up outside T-0040.
3. **`reach <MAP> --revision n`**: on an `active` Map; an already `reached` Map is exit 5, and so is a Map with a `claimed` ticket (exit 5 naming the tickets), so nobody's work is cut off mid-claim. Open tickets are allowed and returned as `left-open: [handles]` beside the `Written` response: they stay frozen fog in the reached Map, and the human may still move them out (084 item 19). Refusing `reach` while any ticket is open was rejected (047 item 12: a Destination is a judgement). History line in the Map: `[active → reached] reached` (084 item 16). Afterwards the Map is frozen and closes the blockers of the tickets depending on it.
4. **`rule-out <TICKET> --revision n --reason <text> [--run R]`**: on an `open` ticket, or a `claimed` one through `Lease.checkRelease` (exit 5 when not claimed, exit 4 when another Run holds it) and `Lease.end`. Any other status is exit 5; a blank `--reason` is exit 2. It sets `reason` and the status `out-of-scope`; the ticket is frozen afterwards. There is no `--gist`: the reason is the Out of scope line, and `show`'s fallback from `gist` to `reason` stays as it is. History line: `[open → out-of-scope] ruled out: <reason>` or `[claimed → out-of-scope] …`.
5. **`ticket withdraw <TICKET> --revision n --reason <text>`**: on an `open` ticket only (exit 5 naming the status otherwise); a blank `--reason` is exit 2. It sets `reason` and the status `withdrawn`; the ticket is frozen afterwards, appears in neither generated section of `show`, is hidden by `list` without `--all`, and closes the blockers of its dependents. History line: `[open → withdrawn] withdrawn: <reason>`.
6. **History**: the lines of `rule-out` and `ticket withdraw` go into the ticket only, as claim and resolve (097 item 11), with the author, the `rN` marker and, for `rule-out`, the Run; `reach` writes into the Map's own History.
7. **`graph [<MAP>] [--all]`**: without a Map, every `active` Map, as `frontier`; with a Map, that Map alone, reached or not. `--all` adds the `reached` Maps and the `withdrawn` tickets, hidden otherwise as in `list`. No `--filter`, no `--type`. The response is `{mermaid}` with `x-cli-text` and `x-cli-fence`, as `at-doc graph` and `at-task graph`.
8. **What `graph` draws**: each Map is a subgraph labelled with its Handle and title, holding the Map itself as a hexagon node and its tickets as boxes. A ticket carries its status class, and `frontier` as well when it is takeable (computed as `Claims` does); a Map node carries `reached` when reached and no class while active. `depends-on` edges use the shared `depends-on` class, to tickets and to Map nodes; `amends` and `supersedes` are dotted edges labelled with the rel; `part-of` is shown by the subgraph, not by an edge. A target outside the drawn scope becomes a `stub` node, `missing` as well when it does not exist, as `DocumentGraph` does. `RoadmapModule.graphClasses()` returns exactly 059 item 12's classes `open`, `frontier`, `claimed`, `resolved`, `out-of-scope`, `withdrawn`, `reached`, overridable through `common.graph.styles.<class>`; an `active` class was rejected.
9. **Responses**: `rule-out` and `ticket withdraw` return the shared `Written`; `reach` returns `Written` plus `left-open`, its `--format md` adding a line "Left open: …" when the list is not empty; `graph` returns `{mermaid}`.
10. **Tests**, through `CliHarness` in a scratch Workspace: `rule-out` (from `open`; from `claimed` with its Run; another Run exit 4; a blank reason exit 2; a frozen ticket exit 5; a stale revision exit 4; `show` listing the line under Out of scope; `frontier` closing the blocker without listing it in `blocked-by`); `ticket withdraw` (from `open`; a claimed ticket exit 5; a blank reason exit 2; in neither section of `show`; hidden by `list` without `--all`; closing its dependents' blocker); `reach` (an `agent:` author exit 5, overriding the fixture's author for the human cases; `left-open` naming the open tickets; a claimed ticket exit 5; an already reached Map exit 5; the Map frozen afterwards, `update` and `log` exit 5; a ticket depending on the Map becoming takeable); `graph` (all active Maps and one Map; `--all` with reached Maps and withdrawn tickets; each status class and `frontier`; a `depends-on` edge to a Map node; an `amends` edge; a stub outside the scope and `missing`; a style override through `common.graph.styles.<class>`); the `InvocationContext` helper in a unit test in `common`; the startup contract check; `--format md` of every new command.
11. **Outputs of T-0040**: `tools/roadmap/src/main/resources/openapi.yaml` (the new operations); `RoadmapModule.java` (`graphClasses()`); `common`'s `InvocationContext.java` (the Agent check); `tools/CLAUDE.md` ("The Tools so far": `at-roadmap`'s scope commands, `reach` refusing an Agent). Its inputs add 084, 097 and this ticket.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/098-detailing-the-roadmap-scope-commands.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.627411800Z r1 agent:author — imported
