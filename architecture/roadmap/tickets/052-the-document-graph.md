---
id: 052
title: The Document graph
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [4, 16, 17, 21, 48, 49, 50, 51]
---

## Question

[Query, output and graph enhancements in P2](048-query-output-and-graph-enhancements.md) gives `at-doc` a `graph` command (T-0024): a Mermaid graph of the Documents and their reference relations, e.g. between specs and ADRs, selected by a [Filter Expression](049-filter-expressions.md). [The Task graph](051-the-task-graph.md) settles the output, the graph model in `common` and the style config `common.graph.styles` for both graphs. Refs are `{id, rel, name?}`; the five built-in rels (`derives-from`, `implements`, `supersedes`, `reviews`, `depends-on`) can be extended per type by `x-rels` ([Extensible frontmatter and references](016-extensible-frontmatter-and-references.md)). Refs to Tasks, Groups, Sets, Loops and Runs name Documents outside `at-doc`'s store. What does the graph select and draw, how is it styled, and how do both graphs share one style config?

## Resolution

Grilled with the human while detailing T-0024. Amends [The Task graph](051-the-task-graph.md). No new terms in `CONTEXT.md`. No ADR.

1. **Command**: `at-doc graph [--type <type>]… [--filter '<expr>']… [--all]` writes a `flowchart LR`. `--type`, `--filter` and `--all` work as in `at-doc list` (`x-cli-values: doc-types` and `doc-filter`; without `--type` every type; `superseded` Documents only with `--all`). No `--ref-to`, `--ref-from`, `--rel`, `--covers`, `--grep`, `--limit`, `--offset` or direction flag. The response is `{mermaid: "<text>"}` with `x-cli-text: mermaid` and `x-cli-fence: mermaid`, as `at-task graph`; not `x-cli-objects`, so `--format fields:` and `print:` are refused (exit 2). There is no `at-spec graph`: `at-doc graph --type spec --type adr` covers it.
2. **Nodes**: every selected Document is a node labelled `<Handle>: <title>`, styled by its status when that is a lifecycle status (`draft`, `review`, `approved`, `superseded`); another status gets no status class. Each Document Type is a `subgraph`.
3. **Stubs**: the target of a ref of a drawn Document that is not itself drawn (outside the filter or type, a hidden `superseded` Document, or a Document of another store such as a Task) is a stub node, labelled with the ref's `id` as stored (ID or Handle), styled `stub`, and never expanded. A ref by Handle and a ref by ID to a store Document reach the same node; refs to other stores are not resolved, so the same Task named once by ID and once by Handle gives two stubs. A target whose type `at-doc` stores but which is not in the store is styled `missing` as well. A stub sits in the subgraph of its type, taken from the prefix of its id. Refs pointing into the selection from Documents that are not drawn are not drawn.
4. **Edges**: one edge per ref, from the referring Document to the target, labelled with the `rel`. Each built-in rel is an edge class of its own name; a rel declared by `x-rels` gets the class `rel`. `supersedes` is thick (`==>`), all others solid.
5. **Styles**: one catalogue of graph classes and their default styles lives in `common`: the classes of [The Task graph](051-the-task-graph.md) and of this graph, one meaning and one default per name (`stub` and the `depends-on` edge are shared). `common.graph.styles.<class>` is checked against the whole catalogue, so a class only one graph draws is never exit 2 in the other; a name outside the catalogue still is. Each graph writes only the classes that occur, as before.
   - Node classes added: `draft`, `review`, `approved`, `superseded`, `missing`. Edge classes added: `derives-from`, `implements`, `supersedes`, `reviews`, `rel`.
6. **Mechanism**: `at-doc` builds the graph in a use case from its store, through the `Graph` model and `Mermaid` writer of `common`, unchanged apart from the catalogue; `at-task`'s style map moves into the catalogue.
