---
id: T-01MB6XD7VCKMKPPKMN7QPQ4XK5
handle: T-0189
type: task
title: Extractors for JavaScript, TypeScript, C and C++
status: draft
revision: 3
created: 2026-12-31T20:42:04.527624571Z
updated: 2026-12-31T20:42:42.100479950Z
author: agent:coder
refs:
  - id: T-01MB6B2W9NNC68AYCAHBSAEBWR
    rel: depends-on
    handle: T-0175
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0210
    glob: roadmap/ticket/TICKET-0210-*.md
  - name: rules
    glob: roadmap/ticket/TICKET-0216-*.md
  - name: paths
    glob: roadmap/ticket/TICKET-0217-*.md
  - name: containers
    glob: roadmap/ticket/TICKET-0218-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
order: 175.5
---
Ship the regex Extractors for JavaScript/TypeScript and C/C++ of [Extractors and chunks](roadmap/ticket/TICKET-0210-extractors-and-chunks.md) item 1 (input `t0210`), on the targets by path ([Targets of relations by path](roadmap/ticket/TICKET-0217-targets-of-relations-by-path.md), input `paths`) and the containers ([Detailing the Extractors for source languages](roadmap/ticket/TICKET-0218-detailing-the-extractors-for-source-lang.md), input `containers`) that T-0175 built. Its Preflight settled the points below with the human (Clarifications C1, C2, C4 and C5 of T-0175).

- **Symbols of JavaScript/TypeScript**: class (expressions and abstract ones too), function, method, getter, setter, generator, a function assigned to `const`, `let` or `var`, `Foo.prototype.bar = function`, `exports.f = function`; in TypeScript also interface, type, enum, namespace and overload signature. The signature is part of the id in TypeScript only.
- **Symbols of C/C++**: function with a body (K&R style too, no mere prototype), struct, union, enum, `enum class`, class, typedef, `using` alias, namespace, constructor, destructor, operator, macro with parameters; class, function and variable template, each specialization of its own; concept. The signature is part of the id in C++ only. A function defined outside its class (`void Order::cancel()`) has the class as its container.
- Attributes where they exist, as written in the source: `form`, `signature` (type annotations included), `annotations`, `type-parameters`, `bases`, `modifiers` and `container`.
- **Imports** lead to the file: `import`, `export … from`, `require` and dynamic `import()` with a relative path, the file extension and `index` files being tried; `#include` in quotes, also without a directory part, and in angle brackets only with one.
- **What they miss** is in the help: path aliases such as `@/x`, packages of the same monorepo imported by name, code produced by macros, what templates instantiate, both branches of an `#ifdef` counting as present, overloads in `.h` files, which are C unless `facts.languages` says otherwise.

The help of `scan` and the row of `facts` in `architecture/README.md` name the new languages.

Tests: per language a fixture with the usual forms of declarations and imports, comments, strings, template literals and regex literals that look like them included; a file whose `#ifdef` leaves the braces unbalanced. Test sources are small and made up for the purpose.

## History

- 2026-12-31T20:42:04.475765149Z r1 agent:coder create content — created
- 2026-12-31T20:42:21.508046690Z r2 agent:coder update content {description, inputs} — updated
- 2026-12-31T20:42:42.098890413Z r3 agent:coder move lifecycle — moved before T-0176
