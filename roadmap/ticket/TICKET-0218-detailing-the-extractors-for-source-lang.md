---
id: TICKET-01MB6XDDFXAJ3KYT8G52GEVESQ
handle: TICKET-0218
type: ticket
title: Detailing the Extractors for source languages
status: resolved
revision: 3
created: 2026-12-31T20:42:10.304680488Z
updated: 2026-12-31T20:42:12.605070408Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB6B0E0SBSA9S3X6GXPQJHK7
    rel: details
    handle: TICKET-0210
kind: detail
tasks:
  - T-0175
  - T-0189
  - T-0176
gist: Symbols are identified by the chain of their containers, found by indentation
  or braces; shipped Extractors can be disabled; JavaScript/TypeScript and C/C++ become
  a Task of their own
resolved: 2026-12-31T20:42:12.599767778Z
session: grilling
---
# Detailing the Extractors for source languages

## Question

How a symbol is identified by what surrounds it, how a shipped Extractor is switched off, and how the Extractors for source languages are cut into Tasks.

## Resolution

Grilled with the human on 2026-12-31 in the Preflight of T-0175 (its Clarifications C3, C6 to C9). Pins down items 1 and 3 of [Extractors and chunks](TICKET-0210-extractors-and-chunks.md) without amending them, and completes item 4 of [Detailing the rules of Extractors](TICKET-0216-detailing-the-rules-of-extractors.md), whose `path#name` stands for a symbol without a container.

1. **Container**: a symbol is identified by the full chain of the symbols around it, functions included: `symbol:<path>#f1` and `symbol:<path>#f1.f2`. An overload keeps its signature in the chain, `Parser.parse(String).helper`. `name` stays the plain name; the attribute `container` holds the chain before it. The word is container, since Scope names the sub-component a Document belongs to. [user]
2. **Containers without a name** are called by what is known of them, in angle brackets: `Order.start.<Runnable>.run`, `<namespace>.helper`, `<function>.init`. The second alike in the same container is `<Runnable#2>`, and so on; another one inserted before them shifts the numbers. They are parts of the chain, no symbols. [user]
3. **How it is found**: by indentation in Python, elsewhere by matching braces, those in comments and strings not counting. A file whose braces do not balance falls back to indentation. An Extractor states which of the two it uses, a rule file of a Workspace too. [agent]
4. **Switching off**: `facts.disabled-extractors: [java]` in the configuration. The rules of these shipped Extractors do not run, and the Workspace may declare its own of the same name. The shared kinds remain. [agent]
5. **The cut**: T-0175 builds the targets by path, the containers and the Extractors for Java and Python; T-0189 those for JavaScript/TypeScript and C/C++, depending on T-0175; T-0176 depends on T-0189. [agent]

## History

- 2026-12-31T20:42:10.260110693Z r1 agent:coder ticket create content — created
- 2026-12-31T20:42:11.414950816Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T20:42:12.600230556Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
