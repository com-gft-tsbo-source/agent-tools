---
id: TICKET-01M8EGSPY4KQ2M73ZQ5G8VFWCE
handle: TICKET-0015
type: ticket
title: Jinja2-compatible template engine for Java
status: resolved
revision: 1
created: 2026-11-27T12:48:31.684018300Z
updated: 2026-11-27T12:48:31.684018300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: research
gist: Jinjava is Jinja-faithful but brings ~9.6 MB / 19+ jars; Pebble is small but
  a Twig dialect; no fit — led to Go templates implemented in-house.
resolved: 2026-11-27T12:48:31.603961400Z
---
# Jinja2-compatible template engine for Java

## Question

Which Java template engines offer Jinja2-compatible syntax and semantics, so that `at-task` and `at-template` can use expressions in `filter` conditions (e.g. `file.path.endswith('.py')`, `file.size > 1000`), indexed access (`files[0]`), sequential `{% set %}`, and filters? Candidates include Jinjava (HubSpot), Pebble and any other maintained option. For each: latest version and release date, licence, Java baseline, runtime transitive dependencies and jar size, maintenance activity, degree of Jinja2 compatibility (expressions, tests like `is defined`, filters, `set`, loops, whitespace control, undefined handling / strict mode), sandboxing (no arbitrary Java method calls from templates), custom loaders (for the Template Search Path), and rendering against plain `Map`/`List` data. Note: the Test Project (`minijinja-cli`) is itself a Jinja engine in Rust; it must not be used as a reference or candidate.

## Resolution

Findings: branch `research/jinja2-engine-java`, file `research/jinja2-engine-java.md` (pushed).

| | Jinjava (HubSpot) | Pebble |
|---|---|---|
| Latest | 2.8.5, 2026-10-29 | 4.1.2, 2026-05-29 |
| Licence / Java | Apache-2.0 / Java 17 | BSD-3 / Java 8 |
| Runtime deps | 17 direct (Guava, 5× Jackson, Javassist, commons-lang3/net, LGPL findbugs annotations …), ~9.6 MB in 19+ jars | unbescape + slf4j-api, ~580 KB in 3 jars |
| Jinja semantics | close: `in`, `a if c else b`, 1-based `loop.index`, ~98 filters, ~45 tests, trim/lstrip blocks, strict via `failOnUnknownTokens` | Twig dialect: 0-based `loop.index`, no `in` (`contains`), `?:`, ~26 filters, `strictVariables` |
| `endswith` | no (only Java `endsWith`) | no (only Java `endsWith`) |
| Sandbox | method-name denylist; allowlist needs a custom `ELResolver` | pluggable `MethodAccessValidator` (allowlist/deny-all = one class) |
| Loaders | `ResourceLocator`, cascading | `Loader<T>`, `DelegatingLoader` |

Other candidates: Carrot (no commits since 2020, licence unclear), jangod (abandoned); other "jinja" artefacts on Maven Central are adapters, not engines.

**Researcher's recommendation**: an in-house Jinja2 subset on the JDK alone, evaluated over plain `Map`/`List` without reflective method calls (no sandbox problem; `endswith` etc. as explicit built-ins). If an external library is required: Jinjava is the only credible Jinja-semantics option but needs a whitelist exception for its whole dependency tree; Pebble only if a Twig dialect is acceptable (Jinja-looking templates would behave differently).

Not verified: no templates executed in either engine; Jinjava's `if/else` expression and `set` scoping in loops; Jinjava's full resolved size.

The engine **choice** is a decision for the human, taken in [Sets and iteration](TICKET-0012-sets-and-iteration.md).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/015-jinja2-compatible-engine.md
- 2026-11-27T12:48:31.603961400Z r1 agent:author — imported
