# Research: Initial whitelist (JSON, YAML, Markdown)

Ticket: `architecture/roadmap/tickets/002-initial-whitelist.md` (research)
Date of research: 2026-11-05

## Question

Which popular, simple Java libraries for JSON, YAML (frontmatter) and Markdown
fit our constraints (Java 21, minimal transitive dependencies, actively
maintained, permissive license, small footprint), and what are their
trade-offs? Can an OpenAPI 3 document be parsed with only the chosen JSON/YAML
library, or does it need a dedicated parser?

## Answer (short)

- **YAML:** `org.snakeyaml:snakeyaml-engine:3.2`. It has no runtime dependencies,
  implements YAML 1.2 (the version the OpenAPI spec recommends), is safe by
  default and uses Apache-2.0.
- **Markdown:** `org.commonmark:commonmark:0.32.0`. It has no runtime
  dependencies, is spec-compliant, actively released and uses BSD-2-Clause.
  We split the `---` frontmatter fence ourselves and pass it to
  snakeyaml-engine. We do **not** use `commonmark-ext-yaml-front-matter`,
  because it parses only a YAML subset.
- **JSON:** `com.google.code.gson:gson:2.15.0` is the smallest footprint: 2 jars,
  about 0.34 MB, Apache-2.0. Its trade-off: the project is officially in
  "maintenance mode". If we later need first-class streaming or data binding,
  or broad ecosystem support (MCP/HTTP stacks in phase 6), the alternative is
  Jackson 3 (`tools.jackson.core:jackson-databind:3.2.4`): 3 jars, about 2.7 MB,
  very active, requires Java 17+.
- **OpenAPI 3:** No dedicated parser is needed to *read* a contract for CLI
  dispatch. An OpenAPI document is a JSON object written as JSON or YAML, and
  JSON is a subset of YAML 1.2. So snakeyaml-engine alone loads both
  `openapi.yaml` and `openapi.json` into a `Map`/`List` tree. Resolving local
  `$ref`s (`#/components/...`) is a small JSON-Pointer walk we write
  ourselves. A dedicated parser (swagger-parser-v3) is only worth it for
  multi-file `$ref` resolution, validation or a typed model. It pulls in about
  15+ artifacts (Jackson 2, SnakeYAML 1.x, swagger-core, jakarta.*,
  commons-*), so we reject it for the whitelist.

## Facts per candidate

Release date is the Maven Central `Last-Modified` header of the jar. Size is
the jar's `Content-Length` on Maven Central. Runtime dependencies are the
compile-scope entries in the published POM. "Java" is the bytecode baseline
from the POM's compiler release/source.

### JSON

| Library | Latest | Released | License | Java | Runtime deps (transitive) | Jar size(s) | Maintenance |
|---|---|---|---|---|---|---|---|
| Jackson 3 `tools.jackson.core:jackson-databind` | 3.2.4 | 2026-10-18 | Apache-2.0 | 17 | jackson-core 3.2.4, jackson-annotations 2.22 (2 jars) | 1,990,007 + 613,344 + 84,211 = **~2.69 MB** | very active |
| Jackson 2 `com.fasterxml.jackson.core:jackson-databind` | 2.22.4 | 2026-10-17 | Apache-2.0 | 8 | jackson-core, jackson-annotations (2 jars) | 1,714,464 + 599,548 + 84,211 = **~2.40 MB** | active (2.x line still released) |
| Gson `com.google.code.gson:gson` | 2.15.0 | 2026-10-24 | Apache-2.0 | 8 | error_prone_annotations 2.50.0 (1 jar) | 316,396 + 20,252 = **~0.34 MB** | released regularly, but README: "Gson is currently in maintenance mode; existing bugs will be fixed, but large new features will likely not be added." |
| minimal-json `com.eclipsesource.minimal-json` | 0.9.5 | 2017-12-09 | MIT | — | none | 34,221 | **README: "minimal-json [UNMAINTAINED]"**, so excluded |
| Parsson `org.eclipse.parsson:parsson` (Jakarta JSON-P impl) | 1.1.9 | 2026-05-26 | EPL-2.0 OR GPL-2.0 w/ Classpath Exception | — | jakarta.json-api 2.1.3 (released 2023-10-20) | 126,630 + 48,629 = ~0.18 MB | active, low cadence; **EPL-2.0 is weak copyleft, not permissive**; API-plus-impl split; no data binding (that would need JSON-B/Yasson) |

Notes:
- Jackson 3 moved to the `tools.jackson.*` group/package. Annotations stay on
  the 2.x group id (`com.fasterxml.jackson.core:jackson-annotations:2.22`,
  per the jackson-bom 3.2.4 comment).
- Jackson's `jackson-core` alone (streaming plus a small tree via databind
  only) is not a useful cut. The tree model `JsonNode` lives in databind.

### YAML

| Library | Latest | Released | License | Java | Runtime deps | Jar size | Notes |
|---|---|---|---|---|---|---|---|
| SnakeYAML Engine `org.snakeyaml:snakeyaml-engine` | 3.2 | 2026-10-03 | Apache-2.0 | 11 | **none** | 309,167 | README: "a **complete** YAML 1.2 processor"; "JavaBeans or any other custom instances are explicitly out of scope"; input cannot make it call arbitrary constructors unless that is explicitly enabled |
| SnakeYAML `org.yaml:snakeyaml` | 2.7 | 2026-08-30 | Apache-2.0 | 8 | **none** | 332,460 | YAML **1.1** (e.g. `yes`/`no`/`on`/`off` become booleans); JavaBean binding; historical CVEs around global tags (2.x hardened defaults) |
| Jackson YAML (3.x) `tools.jackson.dataformat:jackson-dataformat-yaml` | 3.2.4 | 2026-10-18 | Apache-2.0 | 17 | jackson-databind 3, jackson-core 3, **snakeyaml-engine** | 68,018 (+ Jackson 3 + engine ≈ 3.06 MB total) | one tree/binding API for JSON and YAML |
| Jackson YAML (2.x) `com.fasterxml.jackson.dataformat:jackson-dataformat-yaml` | 2.22.4 | 2026-10-17 | Apache-2.0 | 8 | jackson-databind 2, **snakeyaml (1.1)** | 63,706 (+ Jackson 2 + snakeyaml ≈ 2.79 MB total) | — |

### Markdown

| Library | Latest | Released | License | Java | Runtime deps | Jar size | Maintenance |
|---|---|---|---|---|---|---|---|
| commonmark-java `org.commonmark:commonmark` | 0.32.0 | 2026-11-01 | BSD-2-Clause | 11 (since 0.22.0, 2024-03-15) | **none** ("core has no dependencies, extensions in separate artifacts") | 221,729 | very active (0.30.1 2026-10-11, 0.31.0 2026-10-22, 0.32.0 2026-11-01); JPMS module `org.commonmark` |
| `org.commonmark:commonmark-ext-yaml-front-matter` | 0.32.0 | 2026-11-01 | BSD-2-Clause | 11 | commonmark | 22,273 | "a built-in parser that supports a subset of YAML syntax, suitable for simple use cases"; returns `Map<String, List<String>>`; offers `readRawContent` for the raw string |
| flexmark-java `com.vladsch.flexmark:flexmark` | 0.64.8 | **2023-05-23** | BSD-2-Clause | 11 | 10 `flexmark-util-*` jars + `org.jetbrains:annotations:24.0.1` (11 jars) | 446,356 + 636,305 + 30,651 = **~1.11 MB** (12 jars) | no release for about 3.5 years; repo `vsch/flexmark-java` last pushed 2025-04-16 |

## Trade-offs

**JSON: Gson vs. Jackson 3**
- Gson: tiny (2 jars), simple API (`JsonParser.parseString` → `JsonElement`,
  `Gson#toJson`), supports records since 2.10. Downsides: officially in
  maintenance mode (no big new features), no YAML sibling, slower than
  Jackson on large payloads.
- Jackson 3: the de facto standard. It is fast and streaming-capable, and
  `jackson-dataformat-yaml` gives one `JsonNode` tree for both JSON and YAML.
  It is also what most OpenAPI/MCP Java tooling builds on. Downsides: about
  8x the footprint, 3+ jars, a larger API surface.
- Parsson/JSON-P: standard API, but EPL-2.0 (not permissive), a separate
  API jar, and no binding. minimal-json: unmaintained.

**YAML: snakeyaml-engine vs. SnakeYAML**
- Pick engine. It is YAML 1.2, which matches the OpenAPI spec and avoids the
  1.1 `yes`/`no`/`on`/`off` → boolean surprise in frontmatter. It is also
  safe by default and dependency-free. Its "no JavaBeans" limitation fits a
  design that maps frontmatter onto our own records by hand.

**Markdown: commonmark-java vs. flexmark**
- commonmark-java: one dependency-free jar, CommonMark-spec focused, has
  source spans and a `MarkdownRenderer` (round-trip), and releases often.
- flexmark: richer (many extensions, formatter) but 12 jars, and it looks
  dormant.
- For frontmatter, split the leading `---\n...\n---` block with a few lines
  of our own code and parse it with snakeyaml-engine. The commonmark YAML
  extension's subset parser would give us a second, weaker YAML dialect.

## OpenAPI 3 without a dedicated parser

From the OpenAPI Specification (v3.1.1, section "Format"): an OpenAPI
document "is itself a JSON object, which may be represented either in JSON or
YAML format". YAML 1.2 is recommended, tags "MUST be limited to those allowed
by YAML's JSON schema ruleset", and map keys must be scalar strings.
References are resolved by URI. Fragments "SHOULD be interpreted as a
JSON-Pointer", and relative references resolve against the referring
document's base URI.

Consequences:
1. **Loading:** snakeyaml-engine `Load#loadFromString` yields
   `Map<String,Object>` for both YAML and JSON documents, because JSON ⊂
   YAML 1.2. This is enough to iterate `paths`, `operationId`, `parameters`
   and `requestBody` to build CLI subcommands.
2. **`$ref`:** Contracts are written by us, one per tool, so we can require
   self-contained files. Local refs (`#/components/schemas/X`) then need only
   a JSON-Pointer lookup (split on `/`, unescape `~1` and `~0`). That is about
   20 lines of code.
3. **What a dedicated parser adds:** multi-file/remote `$ref` resolution,
   structural validation and a typed model. `io.swagger.parser.v3:swagger-parser-v3:2.1.48`
   (2026-08-31, Apache-2.0) depends on swagger-models, swagger-core 2.2.53,
   swagger-parser-core, swagger-parser-safe-url-resolver, commons-io, snakeyaml,
   jackson-annotations/databind/dataformat-yaml. swagger-core in turn pulls
   jakarta.xml.bind-api, commons-lang3, slf4j-api, jackson-datatype-jsr310,
   swagger-annotations and jakarta.validation-api. That is roughly 15+
   artifacts, counted from the POMs and not fully resolved. It brings Jackson 2
   and SnakeYAML 1.x, contrary to the choices above. It is not suitable for
   the whitelist. Revisit it only if contract validation becomes a requirement
   (for example in a test-scope-only use).

## Recommendation

Initial whitelist (runtime):

```xml
<dependency><groupId>org.snakeyaml</groupId><artifactId>snakeyaml-engine</artifactId><version>3.2</version></dependency>
<dependency><groupId>org.commonmark</groupId><artifactId>commonmark</artifactId><version>0.32.0</version></dependency>
<dependency><groupId>com.google.code.gson</groupId><artifactId>gson</artifactId><version>2.15.0</version></dependency>
```

That is 4 jars (including error_prone_annotations), about 0.87 MB in total,
all permissive licenses (Apache-2.0, BSD-2-Clause).

- Reading OpenAPI needs only snakeyaml-engine. Gson is for JSON *output*
  (CLI `--json`, later MCP/API payloads) and for JSON input where a strict
  JSON parser is preferred.
- Decision point to record as an ADR: if phase 6 (API/MCP) needs streaming,
  rich binding, or a shared JSON+YAML tree, replace Gson with Jackson 3
  (`jackson-databind` 3.2.4, plus optionally `jackson-dataformat-yaml` 3.2.4,
  which already sits on snakeyaml-engine). Keeping JSON behind a small port
  makes that swap cheap.
- Excluded: minimal-json (unmaintained), Parsson (EPL-2.0, API split),
  SnakeYAML 1.1-dialect (`org.yaml:snakeyaml`), flexmark (dormant, 12 jars),
  commonmark-ext-yaml-front-matter (YAML subset), swagger-parser-v3 (heavy).
- Test scope (not on the runtime whitelist): JUnit 5 as already planned.

## Sources

- Maven Central metadata, POMs and jar headers (`https://repo1.maven.org/maven2/...`)
  for every artifact/version listed above, e.g.
  `tools/jackson/core/jackson-databind/3.2.4/jackson-databind-3.2.4.pom`,
  `tools/jackson/jackson-base/3.2.4/jackson-base-3.2.4.pom` (javac 17),
  `tools/jackson/jackson-bom/3.2.4/jackson-bom-3.2.4.pom` (annotations 2.22),
  `com/google/code/gson/gson/2.15.0/gson-2.15.0.pom`,
  `com/google/code/gson/gson-parent/2.15.0/gson-parent-2.15.0.pom` (release 8),
  `org/snakeyaml/snakeyaml-engine/3.2/snakeyaml-engine-3.2.pom` (compiler 11),
  `org/yaml/snakeyaml/2.7/snakeyaml-2.7.pom`,
  `org/commonmark/commonmark/0.32.0/commonmark-0.32.0.pom`,
  `org/commonmark/commonmark-parent/0.32.0/commonmark-parent-0.32.0.pom` (release 11),
  `com/vladsch/flexmark/flexmark/0.64.8/flexmark-0.64.8.pom`,
  `com/vladsch/flexmark/flexmark-util-misc/0.64.8/flexmark-util-misc-0.64.8.pom`,
  `org/eclipse/parsson/project/1.1.9/project-1.1.9.pom` (licenses),
  `io/swagger/parser/v3/swagger-parser-v3/2.1.48/swagger-parser-v3-2.1.48.pom`,
  `io/swagger/core/v3/swagger-core/2.2.53/swagger-core-2.2.53.pom`.
- Gson README (maintenance mode): https://github.com/google/gson
- minimal-json README ("[UNMAINTAINED]"): https://github.com/ralfstx/minimal-json
- SnakeYAML Engine README: https://github.com/snakeyaml/snakeyaml-engine
- commonmark-java README and CHANGELOG: https://github.com/commonmark/commonmark-java ,
  https://github.com/commonmark/commonmark-java/blob/main/CHANGELOG.md
- flexmark-java repository (GitHub API `pushed_at`): https://github.com/vsch/flexmark-java
- OpenAPI Specification 3.1.1, sections 4.2 "Format" and 4.3 "Parsing Documents":
  https://spec.openapis.org/oas/v3.1.1.html
