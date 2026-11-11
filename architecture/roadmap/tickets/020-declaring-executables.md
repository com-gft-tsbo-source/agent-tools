---
id: 20
title: Declaring executables in the contract
labels: [wayfinder:task]
status: closed
assignee: Thomas Brunko
blocked_by: [4, 5, 18]
---

## Question

[ADR 0005](../../adr/0005-tool-with-several-executables.md) lets one Tool expose several executables, each tagged on the operations it offers, and requires that "each tag names an executable the Tool declares". It leaves open *where* a contract declares its executables. [CLI conventions](005-cli-conventions.md) item 8 and the mapping table in [OpenAPI to CLI mapping](004-openapi-cli-mapping.md) still say the executable name *is* `info.x-tool`, which cannot hold for a Tool with two executables (the `facts` Tool: `at-source-inventory`, `at-facts`). How does a contract name its Tool and declare its executables?

## Resolution

Found while building P0. Decided by the human at the P0 review.

1. **`info.x-tool` is the Tool name**: kebab-case, equal to the Maven artifactId and the Tool's configuration section (`hello`, `task`, `facts`). It is no longer the executable name.
2. **Executables are the top-level OpenAPI `tags`**. Each executable is one `tags` entry named `at-<kebab-name>`, and its `description` serves as the executable's help blurb. This is standard OpenAPI, so no new `x-` extension is needed. The two generic extensions stay `x-cli-name` and `x-cli-stream`.
3. **Operation `tags` may only name declared executables.** Every operation carries at least one, as ADR 0005 requires. Tags for any other grouping purpose are not allowed. Command grouping comes from the dot-separated `operationId`.
4. **The contract checks enforce this at startup.** They reject:
   - an `info.x-tool` that is not kebab-case;
   - a contract with no top-level tag;
   - a top-level tag not of the form `at-<kebab-name>`;
   - an operation without a tag, or with a tag that is not declared.
5. **Launchers are generated from the declared executables** of every Tool on the build's class path (the `assembly` module), so there is no hand-kept list of executables. `--version` reports both names: `{"executable": "at-hello", "tool": "hello", …}`.

Example (one executable):

```yaml
info:
  title: Demo Tool
  version: 1.0.0
  x-tool: hello
tags:
  - name: at-hello
    description: The demo executable.
paths:
  /greetings/{name}:
    get:
      operationId: greet
      tags: [at-hello]
```

For the `facts` Tool (P3/P7): `x-tool: facts`, `tags: [{name: at-source-inventory}, {name: at-facts}]`.
