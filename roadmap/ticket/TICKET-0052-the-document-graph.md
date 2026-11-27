---
id: TICKET-01M8EGSPYCSKMPWSDAWXAZ5NPG
handle: TICKET-0052
type: ticket
title: The Document graph
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: depends-on
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY4ACMP9QQVJ64GYKDZ
    rel: depends-on
    handle: TICKET-0016
  - id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
    rel: depends-on
    handle: TICKET-0017
  - id: TICKET-01M8EGSPY4J9HT5G7TBYJ2MQM7
    rel: depends-on
    handle: TICKET-0021
  - id: TICKET-01M8EGSPYCF1KSTWN9BE9F96DS
    rel: depends-on
    handle: TICKET-0048
  - id: TICKET-01M8EGSPYCA78SWKQ8HQY8DPT5
    rel: depends-on
    handle: TICKET-0049
  - id: TICKET-01M8EGSPYCATPG8AR32SW15YWV
    rel: depends-on
    handle: TICKET-0050
  - id: TICKET-01M8EGSPYCPKQBGJP71S3E67CN
    rel: depends-on
    handle: TICKET-0051
  - id: TICKET-01M8EGSPYCPKQBGJP71S3E67CN
    rel: amends
    handle: TICKET-0051
kind: grilling
gist: '`at-doc graph [--type …] [--filter …] [--all]` writes a Mermaid `flowchart
  LR` like `at-task graph`: Documents by lifecycle status in Document Type subgraphs,
  stubs (labelled as the ref stores them, `missing` when absent from the store) for
  ref targets not drawn, one edge per ref labelled with its rel; one catalogue of
  graph classes in `common` for both graphs, against which `common.graph.styles` is
  checked (T-0024).'
resolved: 2026-11-27T12:48:31.612000100Z
---
# The Document graph

## Question

[Query, output and graph enhancements in P2](TICKET-0048-query-output-and-graph-enhancements-in-p.md) gives `at-doc` a `graph` command (T-0024): a Mermaid graph of the Documents and their reference relations, e.g. between specs and ADRs, selected by a [Filter Expression](TICKET-0049-filter-expressions.md). [The Task graph](TICKET-0051-the-task-graph.md) settles the output, the graph model in `common` and the style config `common.graph.styles` for both graphs. Refs are `{id, rel, name?}`; the five built-in rels (`derives-from`, `implements`, `supersedes`, `reviews`, `depends-on`) can be extended per type by `x-rels` ([Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md)). Refs to Tasks, Groups, Sets, Loops and Runs name Documents outside `at-doc`'s store. What does the graph select and draw, how is it styled, and how do both graphs share one style config?

## Resolution

Grilled with the human while detailing T-0024. Amends [The Task graph](TICKET-0051-the-task-graph.md). No new terms in `CONTEXT.md`. No ADR.

1. **Command**: `at-doc graph [--type <type>]… [--filter '<expr>']… [--all]` writes a `flowchart LR`. `--type`, `--filter` and `--all` work as in `at-doc list` (`x-cli-values: doc-types` and `doc-filter`; without `--type` every type; `superseded` Documents only with `--all`). No `--ref-to`, `--ref-from`, `--rel`, `--covers`, `--grep`, `--limit`, `--offset` or direction flag. The response is `{mermaid: "<text>"}` with `x-cli-text: mermaid` and `x-cli-fence: mermaid`, as `at-task graph`; not `x-cli-objects`, so `--format fields:` and `print:` are refused (exit 2). There is no `at-spec graph`: `at-doc graph --type spec --type adr` covers it.
2. **Nodes**: every selected Document is a node labelled `<Handle>: <title>`, styled by its status when that is a lifecycle status (`draft`, `review`, `approved`, `superseded`); another status gets no status class. Each Document Type is a `subgraph`.
3. **Stubs**: the target of a ref of a drawn Document that is not itself drawn (outside the filter or type, a hidden `superseded` Document, or a Document of another store such as a Task) is a stub node, labelled with the ref's `id` as stored (ID or Handle), styled `stub`, and never expanded. A ref by Handle and a ref by ID to a store Document reach the same node; refs to other stores are not resolved, so the same Task named once by ID and once by Handle gives two stubs. A target whose type `at-doc` stores but which is not in the store is styled `missing` as well. A stub sits in the subgraph of its type, taken from the prefix of its id. Refs pointing into the selection from Documents that are not drawn are not drawn.
4. **Edges**: one edge per ref, from the referring Document to the target, labelled with the `rel`. Each built-in rel is an edge class of its own name; a rel declared by `x-rels` gets the class `rel`. `supersedes` is thick (`==>`), all others solid.
5. **Styles**: one catalogue of graph classes and their default styles lives in `common`: the classes of [The Task graph](TICKET-0051-the-task-graph.md) and of this graph, one meaning and one default per name (`stub` and the `depends-on` edge are shared). `common.graph.styles.<class>` is checked against the whole catalogue, so a class only one graph draws is never exit 2 in the other; a name outside the catalogue still is. Each graph writes only the classes that occur, as before.
   - Node classes added: `draft`, `review`, `approved`, `superseded`, `missing`. Edge classes added: `derives-from`, `implements`, `supersedes`, `reviews`, `rel`.
6. **Mechanism**: `at-doc` builds the graph in a use case from its store, through the `Graph` model and `Mermaid` writer of `common`, unchanged apart from the catalogue; `at-task`'s style map moves into the catalogue.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/052-the-document-graph.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.612000100Z r1 agent:author — imported
