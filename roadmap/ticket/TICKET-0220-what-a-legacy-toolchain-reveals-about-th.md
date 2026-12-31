---
id: TICKET-01MB7243AYD4W1MG2E15E5VP53
handle: TICKET-0220
type: ticket
title: What a Legacy Toolchain reveals about the sources
status: resolved
revision: 4
created: 2026-12-31T22:04:27.874835405Z
updated: 2026-12-31T22:21:14.457357547Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: research
gist: Compilers give resolved calls, types, includes and link facts, mostly within
  reach of a small script but rarely in a stable format; C/C++ needs the build's options,
  and querying a Make, CMake or Gradle build already runs project code
resolved: 2026-12-31T22:21:14.451936327Z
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

## Resolution

The compilers, linkers and build tools can report what the regex Extractors cannot: resolved calls, types, the include tree, link-level relations and the options of the build. The Research Note [What a Legacy Toolchain reveals about the sources](../../docs/research-note/NOTE-0001-what-a-legacy-toolchain-reveals-about-th.md) has the commands per family, a comparison table and the list of commands that can run project code. It rests on documentation and published source code; no command was run.

1. **Calls and types**: Clang's AST or libclang for C/C++, `gcc -fcallgraph-info` where only GCC compiles the code, the Compiler Tree API or bytecode for Java, the compiler API for TypeScript and JavaScript (new and different from TypeScript 7.1 on). Python has no equivalent of its own.
2. **Format and stability**: few outputs are versioned or declared stable, among them the CMake file API, MSVC's `/sourceDependencies`, pip's report and the JSON of ctags. Clang's JSON dump of the AST expressly has no stability between major releases. A small script reaches JSON Lines from most of them.
3. **Needs**: C/C++ needs the options of the build, best as `compile_commands.json`; Java and TypeScript need the dependencies; linker and bytecode facts need the products of a build.
4. **Running project code** does not coincide with building: `make -n`, every Gradle command that loads the project and a CMake configure run project code. `javac` looks for annotation processors (by default up to JDK 22) and self-starting plug-ins on the class path; `-proc:none` alone does not seem to stop the latter.
5. **Blind spots**: one build configuration, reflection, indirect calls, generated code. libclang can list the lines the preprocessor skipped, so coverage can be stated by line.
6. **Older and proprietary compilers** offer listings with cross-references and expanded sources, some a machine-readable side file, such as `ADATA` of Enterprise COBOL or Oracle's PL/Scope.

## History

- 2026-12-31T22:04:27.817059396Z r1 agent:wayfinder ticket create content — created
- 2026-12-31T22:04:46.506314593Z r2 agent:wayfinder ticket update content {question} — updated
- 2026-12-31T22:09:58.535959053Z r3 agent:researcher [open → claimed] claim lifecycle — claimed
- 2026-12-31T22:21:14.452438623Z r4 agent:researcher [claimed → resolved] ticket resolve content — resolved
