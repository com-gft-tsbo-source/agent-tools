---
id: ADR-01M7MR02CTZF51KSHPNQKCX3MK
handle: ADR-0004
type: adr
title: Go text/template as the single template language, implemented in-house
status: approved
revision: 1
created: 2026-11-06T00:00:00.000000000Z
updated: 2026-11-17T12:34:04.826089000Z
author: human:Thomas Brunko
refs: []
---

# Go text/template as the single template language, implemented in-house

All templates in the framework use Go's `text/template` language: Task, Set and Loop definitions as well as Prompt Templates. We implement it ourselves in Java (`common/template`) as a **complete** implementation, with a small function library of our own. Sets and Loops need real conditions (`filter`), indexed access (`index .files 0`) and an iteration counter, which logic-less Mustache cannot express. Go templates offer this with a language small enough to implement completely, rather than as a permanent subset. They are also secure by construction: a template can only call functions we register, so there are no Java method calls and no sandbox to maintain.

## Considered Options

- **JMustache** (the earlier choice): no conditions and no indexed access, and the last release is from 2023.
- **Jinjava** (Jinja2-faithful): about 9.6 MB in 19+ jars, against the Whitelist principle. Restricting method calls needs a custom resolver.
- **Pebble**: small, but a Twig dialect, so templates that look like Jinja would behave differently.
- **Our own Jinja2 subset**: always only a subset of a large language, and calls to Java methods would have to be excluded deliberately.
- **Real Jinja2 via embedded or external Python** (GraalPy, CPython subprocess): seconds of startup or an external runtime on every host, for CLIs that render on every call.
- **Go templates in Task definitions only, Mustache in Prompts**: rejected because it means two languages, with the same variable written differently depending on the file.

## Consequences

- JMustache leaves the Whitelist; the template engine depends on the JDK alone.
- Syntax everywhere: `{{ .task.title }}`, `{{ .vars.table }}`, `{{ if … }}`, `{{ range … }}`, `{{ template "…" . }}`. Strict on missing keys.
- Literal braces: `{{"{{"}}`, or per-entry `delims`; `render: false` switches rendering off.
- Building the engine is part of P1. A conformance test suite against Go's documented `text/template` behaviour keeps it complete.
- Details: [Sets and iteration](../../architecture/roadmap/tickets/012-sets-and-iteration.md), research in [Jinja2-compatible template engine for Java](../../architecture/roadmap/tickets/015-jinja2-compatible-engine.md).
