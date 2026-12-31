---
id: TICKET-01MB7243AYD4W1MG2E15E5VP53
handle: TICKET-0220
type: ticket
title: What a Legacy Toolchain reveals about the sources
status: open
revision: 2
created: 2026-12-31T22:04:27.874835405Z
updated: 2026-12-31T22:04:46.511086973Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: research
---
# What a Legacy Toolchain reveals about the sources

## Question

Which facts about source code can its own compilers, linkers, build tools and common analysers report, and at what price?

For C/C++ (GCC, Clang, MSVC), Java, Python and JavaScript/TypeScript, and for linkers and build tools:

- Which command yields which facts: syntax tree, symbols, resolved types, calls, includes and imports, link map, the sources and options of a build?
- In which format, how stable is it between versions, and can a small script turn it into JSON Lines?
- What does it need: the file alone, its headers and dependencies, the options of the build, or a finished build? Which commands execute code of the project, such as build scripts, plugins, annotation processors or macros?
- Where does it fall short: inactive preprocessor branches, reflection, dynamic dispatch, incomplete sources?
- What do older and proprietary compilers typically offer, such as listings, cross-references and preprocessed output?

Use primary sources, the documentation of the tools. [Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md) waits for the answer, and the shipped guidance per language family builds on it.

## History

- 2026-12-31T22:04:27.817059396Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:46.506314593Z r2 agent:wayfinder ticket update content {question} — updated
