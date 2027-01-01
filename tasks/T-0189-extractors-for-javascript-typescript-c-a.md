---
id: T-01MB6XD7VCKMKPPKMN7QPQ4XK5
handle: T-0189
type: task
title: Extractors for JavaScript, TypeScript, C and C++
status: done
revision: 13
created: 2026-12-31T20:42:04.527624571Z
updated: 2026-12-31T21:51:12.940783390Z
author: agent:coder
refs:
  - id: T-01MB6B2W9NNC68AYCAHBSAEBWR
    rel: depends-on
    handle: T-0175
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: input
    handle: TICKET-0214
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB6B0E0SBSA9S3X6GXPQJHK7
    rel: input
    handle: TICKET-0210
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB6VNCDW66QB185DBTNPMSST
    rel: input
    handle: TICKET-0216
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB6XDA04BBSDPNBVV4XJBMG2
    rel: input
    handle: TICKET-0217
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB6XDDFXAJ3KYT8G52GEVESQ
    rel: input
    handle: TICKET-0218
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB6XDDFXAJ3KYT8G52GEVESQ
    rel: detailed-by
    handle: TICKET-0218
    pins:
      preflight:
        revision: 3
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
preflight-validation:
  revision: 6
  policy: v2
---
Ship the regex Extractors for JavaScript/TypeScript and C/C++ of [Extractors and chunks](roadmap/ticket/TICKET-0210-extractors-and-chunks.md) item 1 (input `t0210`), on the targets by path ([Targets of relations by path](roadmap/ticket/TICKET-0217-targets-of-relations-by-path.md), input `paths`) and the containers ([Detailing the Extractors for source languages](roadmap/ticket/TICKET-0218-detailing-the-extractors-for-source-lang.md), input `containers`) that T-0175 built. Its Preflight settled the points below with the human (Clarifications C1, C2, C4 and C5 of T-0175).

- **Two Extractors**: `javascript` for JavaScript and TypeScript, `c` for C and C++; `facts.disabled-extractors` switches off one of these, not a single language.
- **Symbols of JavaScript/TypeScript**: class (expressions and abstract ones too), function, method, getter, setter, generator, a function assigned to `const`, `let` or `var`, `Foo.prototype.bar = function`, `exports.f = function`; in TypeScript also interface, type, enum, namespace and overload signature. The signature is part of the id in TypeScript only. Functions in an object literal (`load() {}`, `save: function () {}`, `list: () => {}`) have the form `method` and the variable as their container (`api.load`), which is no symbol itself; the container is `<exports>` for `module.exports = {}` and `<object>` for an object without a name. A function or class without a name is the symbol `default` after `export default` and `exports` after `module.exports =`; any other is only the container `<function>`.
- **Symbols of C/C++**: function with a body (K&R style too, no mere prototype), struct, union, enum, `enum class`, class, typedef, `using` alias, namespace, constructor, destructor, operator, macro with parameters; class, function and variable template, each specialization of its own; concept. The signature is part of the id in C++ only. A function defined outside its class (`void Order::cancel()`) has the class as its container. `typedef struct { } Order` is one symbol `Order` of the form `struct`, likewise for union and enum; `typedef struct order { } Order` gives `order` as `struct` and `Order` as `typedef`. The rules of C++ read `.h` files too, which count as C: ids there have no signature, and overloads share one.
- Attributes where they exist, as written in the source: `form`, `signature` (type annotations included), `annotations`, `type-parameters`, `bases`, `modifiers` and `container`.
- **Imports** lead to the file: `import`, `export … from`, `require` and dynamic `import()` with a relative path, the file extension and `index` files being tried; `#include` in quotes, also without a directory part, and in angle brackets only with one.
- **What they miss** is in the help: path aliases such as `@/x`, packages of the same monorepo imported by name, code produced by macros, what templates instantiate, both branches of an `#ifdef` counting as present, overloads in `.h` files unless `facts.languages` makes them C++.

The help of `scan` and the row of `facts` in `architecture/README.md` name the new languages.

Tests: per language a fixture with the usual forms of declarations and imports, comments, strings, template literals and regex literals that look like them included; a file whose `#ifdef` leaves the braces unbalanced; classes and overloads in a `.h` file, with and without `facts.languages`; object literals and exports without a name. The results are compared once with a real parser where one is at hand, outside the test suite. Test sources are small and made up for the purpose.

## Clarifications

### C1 — 2026-12-31T21:09:19.149354543Z preflight [agent, grilling]

**Question**: Do the C++ rules read .h files, which count as C? [Task]

**Answer**: Yes: classes, namespaces and templates in .h files are found too. Ids there have no signature, so overloads in a .h file share one id; facts.languages {".h": "C++"} gives them signatures.

### C2 — 2026-12-31T21:09:21.791383456Z preflight [agent, grilling]

**Question**: How many Extractors are there? [Task]

**Answer**: Two: javascript for JavaScript and TypeScript, c for C and C++. facts.disabled-extractors switches off a pair, not a single language.

### C3 — 2026-12-31T21:09:24.801119810Z preflight [agent, grilling]

**Question**: Are functions in an object literal symbols? [Task]

**Answer**: Yes, of the form method, for load() {}, save: function () {} and list: () => {}; the variable is their container (api.load) and no symbol itself. For module.exports = {} the container is <exports>, for an object without a name <object>.

### C4 — 2026-12-31T21:09:27.525446364Z preflight [agent, grilling]

**Question**: What are exported functions and classes without a name called? [Task]

**Answer**: default for export default, exports for module.exports = function or class. Every other function without a name, such as a callback, is only the container <function>.

### C5 — 2026-12-31T21:09:30.332851872Z preflight [agent, grilling]

**Question**: Which symbols does a typedef with a body give? [Task]

**Answer**: typedef struct { } Order is one symbol Order of the form struct, likewise union and enum; typedef struct order { } Order is two, order as struct and Order as typedef.

### C6 — 2026-12-31T21:42:21.811841757Z execute [user, grilling]

**Question**: Are functions assigned to other properties and to class fields symbols? [Task]

**Answer**: Yes: this.run = function, App.utils.load = function and the class field handle = () => {} are symbols too. What stands before the last name is the container, without this: App.utils.load, Shop.handle.

**Why**: Both are common, in older JavaScript and in React classes.

**Proposed**: Leave them out, as only a container, and name the gap in the help

## History

- 2026-12-31T20:42:04.475765149Z r1 agent:coder create content — created
- 2026-12-31T20:42:21.508046690Z r2 agent:coder update content {description, inputs} — updated
- 2026-12-31T20:42:42.098890413Z r3 agent:coder move lifecycle — moved before T-0176
- 2026-12-31T21:06:49.703787961Z r4 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T21:09:19.149354543Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-31T21:09:21.791383456Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2026-12-31T21:09:24.801119810Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2026-12-31T21:09:27.525446364Z agent:coder log lifecycle — decision C4 [agent, grilling]
- 2026-12-31T21:09:30.332851872Z agent:coder log lifecycle — decision C5 [agent, grilling]
- 2026-12-31T21:09:40.040661983Z r5 agent:coder refine content {description} — refined
- 2026-12-31T21:09:43.069236446Z r6 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled C++ rules on .h files, two Extractors, object literals, exports without a name and typedefs with a body (C1 to C5).; waiting for approval
- 2026-12-31T21:10:21.625462259Z r7 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T21:12:43.379604136Z r8 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T21:38:55.366435835Z agent:coder log lifecycle — Checked on real sources outside the test suite: TypeScript parser 3533 of 3537 TypeScript and 8991 of 9002 JavaScript symbols; C and C++ 6726 of 6781 functions ctags lists, the rest mostly names built by macros; Java and Python unchanged. Full mvn verify green, afterwards only a line of the help rewrapped and the facts tests run.
- 2026-12-31T21:39:00.444164069Z r9 agent:coder [in-progress → in-review] finish lifecycle — finished: Extractors javascript (JavaScript, TypeScript) and c (C, C++) with imports and includes by path. Look beyond the outputs at facts/javascript.json, c.json and ScriptAndCLanguagesCliTest, and at RunRules: a rule may say inside, and an entity or container that starts in the head of another is left out, which also ends the enum constant gap of java. New besides: ${group:dots}, and .tcc, .tpp and .ipp count as C++.; waiting for review
- 2026-12-31T21:40:54.038690870Z r10 agent:coder [in-review → open] redo lifecycle — reopened: redo T-0189
- 2026-12-31T21:41:00.527245871Z r11 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T21:42:21.811841757Z agent:coder log lifecycle — decision C6 [user, grilling]
- 2026-12-31T21:48:58.161294521Z agent:coder log lifecycle — Reopened at the human's wish (C6): functions assigned to properties and class fields. TypeScript parser again: 3575 of 3579 TypeScript and 10096 of 10115 JavaScript symbols; full mvn verify green.
- 2026-12-31T21:49:03.179718760Z r12 agent:coder [in-progress → in-review] finish lifecycle — finished: Extractors javascript (JavaScript, TypeScript) and c (C, C++) with imports and includes by path, functions assigned to properties and class fields included (C6). Look beyond the outputs at facts/javascript.json, c.json and ScriptAndCLanguagesCliTest, and at RunRules: a rule may say inside, and an entity or container that starts in the head of another is left out, which also ends the enum constant gap of java. New besides: ${group:dots}, and .tcc, .tpp and .ipp count as C++.; waiting for review
- 2026-12-31T21:51:12.940387371Z r13 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0177
