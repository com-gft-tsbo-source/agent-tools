---
id: T-01MB6B2W9NNC68AYCAHBSAEBWR
handle: T-0175
type: task
title: Extractors for source languages
status: done
revision: 8
created: 2026-12-31T15:21:50.649760294Z
updated: 2026-12-31T21:06:34.880251819Z
author: agent:meta
refs:
  - id: T-01MB6B2S7AWVNYVH0GMMQN4A49
    rel: depends-on
    handle: T-0174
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
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: input
    handle: TICKET-0018
    via:
      - glob
    pins:
      preflight:
        revision: 1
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
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: detailed-by
    handle: TICKET-0214
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB6VNCDW66QB185DBTNPMSST
    rel: detailed-by
    handle: TICKET-0216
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
  - name: t0018
    glob: roadmap/ticket/TICKET-0018-*.md
  - name: rules
    glob: roadmap/ticket/TICKET-0216-*.md
  - name: paths
    glob: roadmap/ticket/TICKET-0217-*.md
  - name: containers
    glob: roadmap/ticket/TICKET-0218-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
  - path: tools/facts/src/main/resources/facts/extractor.schema.json
  - path: architecture/README.md
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Ship the regex Extractors for Java and Python of [Extractors and chunks](roadmap/ticket/TICKET-0210-extractors-and-chunks.md) item 1 (input `t0210`), with the two mechanisms the rules of T-0174 lack for them. T-0189 ships those for JavaScript/TypeScript and C/C++ on the same mechanisms.

- **Targets by path**: [Targets of relations by path](roadmap/ticket/TICKET-0217-targets-of-relations-by-path.md) (input `paths`), a new form of the end of a relation in a rule.
- **Containers**: [Detailing the Extractors for source languages](roadmap/ticket/TICKET-0218-detailing-the-extractors-for-source-lang.md) (input `containers`) items 1 to 3, by indentation and by braces, both built here; rules of a Workspace may use them.
- **Switching off** a shipped Extractor: item 4 there, `facts.disabled-extractors`.
- **The kinds**: `symbol`, `defines`, `imports` and `calls` are declared by the Tool and shared; `calls` stays empty. A Workspace's own declaration of one of them is refused, naming it.
- **Symbols** (C5), no fields, variables or parameters. Java: class, interface, enum, record, annotation and its elements, method, constructor (compact ones too), module; the signature is part of the id. Python: class, function, method (`async` ones too), nested function, lambda assigned to a name, type alias. Attributes where they exist, as written in the source: `form`, `signature` (type annotations included), `annotations`, `type-parameters`, `bases`, `modifiers` and `container`.
- **Imports** (C1) lead from the file to the file they name, a Java wildcard import to the directory; static imports and imports of nested classes to the file of the class; Python's relative imports, packages (`__init__.py`) and `from package import module` included.
- **What they miss** (C4) is in the help: use of a class of the same package without an import, fully qualified names in code, imports built at runtime, all but the first module of `import a, b`; what a decorator does.

The help of `scan`, the row of `facts` in `architecture/README.md` and the term Container in `CONTEXT.md` are updated. An invalid name in `facts.disabled-extractors` is a usage error.

Tests: per language a fixture with the usual forms of declarations and imports, comments, strings and text blocks that look like them included; same-named methods of two classes in one file, nested functions, an anonymous class twice in one method; a file with unbalanced braces; every step of the search for a path, with an ambiguous one and a library name that a file of the project has too; a disabled Extractor and one replaced by the Workspace. The Scan of 5000 generated files stays within seconds. Test sources are small and made up for the purpose.

## Clarifications

### C1 — 2026-12-31T20:39:01.610846202Z preflight [agent, grilling]

**Question**: What does an import point to? [Task]

**Answer**: The file, not the symbol; a Java wildcard import points to the directory. A symbol belongs to its file's element in a comparison anyway.

### C2 — 2026-12-31T20:39:04.112264909Z preflight [agent, grilling]

**Question**: How is the file an import names found? [decision]

**Answer**: By path, a new way for a rule to name the end of a relation: one or more candidates such as com/acme/Order.java. A relative one (./x, ../x) only from the directory of the importing file; any other first upwards, in that directory and every one above it, the nearest winning; then anywhere in the Scan when exactly one file's path ends that way, several being ambiguous. The last step is left out for a name without a directory part (Python import json, C <string.h>), except C's quoted include.

### C3 — 2026-12-31T20:39:06.442136593Z preflight [agent, grilling]

**Question**: Can a Workspace switch off or replace a shipped Extractor? [detail]

**Answer**: Yes, facts.disabled-extractors: [java] in the configuration: its rules do not run and the Workspace may declare its own java.json. The shared kinds such as symbol remain. It holds for the Extractors of T-0176 too.

### C4 — 2026-12-31T20:39:08.806407887Z preflight [agent, grilling]

**Question**: What do the rules knowingly miss? [Task]

**Answer**: The help lists it. Java: use of classes of the same package without an import, fully qualified names in code. Python: imports built at runtime, all but the first module of import a, b. JavaScript/TypeScript: path aliases such as @/x, packages of the same monorepo imported by name. C/C++: code produced by macros, both branches of an #ifdef counting as present, overloads in .h files, which are C unless facts.languages says otherwise.

### C5 — 2026-12-31T20:41:51.974765831Z preflight [user, grilling]

**Question**: Which symbols count per language, and with which attributes? [Task]

**Answer**: Types and functions, no fields, variables or parameters, except variable templates. Java: class, interface, enum, record, annotation and its elements, method, constructor (compact ones too), module. Python: class, function, method, nested function, lambda assigned to a name, type alias. JavaScript/TypeScript: class (expressions and abstract ones too), function, method, getter, setter, generator, function assigned to const, let or var, Foo.prototype.bar = function, exports.f = function; TypeScript also interface, type, enum, namespace, overload signature. C/C++: function with a body (K&R style too, no mere prototype), struct, union, enum, enum class, class, typedef, using alias, namespace, constructor, destructor, operator, macro with parameters, class, function and variable template, each specialization of its own, concept. Attributes where they exist, as written: form, signature (with type annotations), annotations, type-parameters, bases, modifiers. What templates instantiate or a decorator does is not found; an external Extractor may add it through ingest.

**Why**: The human missed advanced features such as template metaprogramming and Python annotations.

**Proposed**: A shorter list without templates, decorators, annotations and base types

### C6 — 2026-12-31T20:41:54.480595890Z preflight [user, grilling]

**Question**: How does the id of a symbol show what surrounds it? [detail]

**Answer**: By the full chain of enclosing symbols, functions included: f1 and f1.f2; an overload keeps its signature in the chain, Parser.parse(String).helper. The name stays plain, the attribute container holds the chain before it. The term is container, since Scope already names the sub-component of a Document.

**Proposed**: Only the class around a method

### C7 — 2026-12-31T20:41:56.768247451Z preflight [user, grilling]

**Question**: What are containers without a name called? [detail]

**Answer**: By what is known of them, in angle brackets: Order.start.<Runnable>.run, <namespace>.helper, <function>.init. The second alike in the same container is <Runnable#2>, and so on; another one inserted before shifts the numbers. They are no symbols, only parts of the chain.

**Proposed**: none, raised by the human

### C8 — 2026-12-31T20:41:59.291807443Z preflight [agent, grilling]

**Question**: How is the container found? [detail]

**Answer**: By indentation in Python; elsewhere by matching braces, those in comments and strings not counting. A file whose braces do not balance falls back to indentation. An Extractor states which of the two it uses, a rule file too.

### C9 — 2026-12-31T20:42:01.508813996Z preflight [agent, grilling]

**Question**: Is T-0175 split? [detail]

**Answer**: Yes: T-0175 builds the targets by path and the containers with the Extractors for Java and Python; a new Task after it the Extractors for JavaScript/TypeScript and C/C++, on which T-0176 then depends.

## History

- 2026-12-31T15:21:50.596367984Z r1 agent:meta create content — created
- 2026-12-31T20:32:47.561955923Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T20:39:01.610846202Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-31T20:39:04.112264909Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2026-12-31T20:39:06.442136593Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2026-12-31T20:39:08.806407887Z agent:coder log lifecycle — decision C4 [agent, grilling]
- 2026-12-31T20:41:51.974765831Z agent:coder log lifecycle — decision C5 [user, grilling]
- 2026-12-31T20:41:54.480595890Z agent:coder log lifecycle — decision C6 [user, grilling]
- 2026-12-31T20:41:56.768247451Z agent:coder log lifecycle — decision C7 [user, grilling]
- 2026-12-31T20:41:59.291807443Z agent:coder log lifecycle — decision C8 [agent, grilling]
- 2026-12-31T20:42:01.508813996Z agent:coder log lifecycle — decision C9 [agent, grilling]
- 2026-12-31T20:42:13.721697694Z agent:coder log lifecycle — recorded in TICKET-0217: C2; recorded in TICKET-0218: C3, C6, C7, C8, C9; new Task T-0189
- 2026-12-31T20:42:18.513443458Z r3 agent:coder refine content {description, outputs, inputs} — refined
- 2026-12-31T20:42:28.144775509Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled the symbols and their attributes, targets by path, containers, disabling an Extractor and what the rules miss (C1 to C9), recorded in TICKET-0217 and TICKET-0218, and moved JavaScript/TypeScript and C/C++ to the new T-0189, on which T-0176 now depends.; waiting for approval
- 2026-12-31T20:44:50.458674375Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T20:48:17.414044451Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T21:04:09.220413118Z agent:coder log lifecycle — Checked against real parsers: 7140 of 7140 types and methods javac finds in this repository's Java sources, 1977 imports all to the right file; 16146 of 16147 of Python's ast in 408 standard library files, the missing one sharing its id with a lambda. 5000 generated files scan in 8 s; full mvn verify green.
- 2026-12-31T21:04:26.938685957Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Extractors for Java and Python with containers (domain/Nesting), import targets by path (domain/PathIndex), parts of regexes and facts.disabled-extractors. Look beyond the outputs at facts/symbols.json, java.json and python.json, RunRules and SourceLanguagesCliTest. New beyond the description: parts in a declaration, ${group:path}, and the manifest lists only Extractors whose rules select a file of the Scan.; waiting for review
- 2026-12-31T21:06:34.879839801Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0176
