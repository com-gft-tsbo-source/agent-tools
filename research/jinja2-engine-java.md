# Jinja2-compatible template engine for Java

Research for ticket 015 (`architecture/roadmap/tickets/015-jinja2-compatible-engine.md`).
Researched 2026-11-06. All facts are from Maven Central POMs/jars, the projects' source trees at
their release tags, and the projects' own docs. Facts not checked are listed under "Not verified".

## Question

Which Java template engines offer Jinja2-compatible syntax and semantics for `at-task` /
`at-template`: expressions in `filter` conditions (`file.path.endswith('.py')`, `file.size > 1000`),
indexed access (`files[0]`), sequential `{% set %}`, filters, tests (`is defined`), loops, whitespace
control, undefined handling, sandboxing, custom loaders, rendering against plain `Map`/`List` data?

Project constraints: JDK preferred; external libraries only via whitelist (currently
snakeyaml-engine, commonmark, gson, jmustache); small, few dependencies, permissive licence.

## Candidates found

| | Jinjava (HubSpot) | Pebble | Carrot (codeka) |
|---|---|---|---|
| Coordinates | `com.hubspot.jinjava:jinjava` | `io.pebbletemplates:pebble` | `au.com.codeka:carrot` |
| Latest version | 2.8.5, 2026-10-29 [1][2] | 4.1.2, 2026-05-29 [3] | 2.4.5, 2020-05-22 [4] |
| Licence | Apache-2.0 [1] | BSD-3-Clause [5] | unclear (GitHub reports NOASSERTION) [6] |
| Java baseline | **17** (bytecode major 61; `X-HubSpot-Target-Jdk: 17`; CHANGES 2.8.0 "Target Java 17"). README still says "Java >= 8"; that is stale [1][2][7] | **8** (bytecode major 52; manifest `Java-Version: 8`) [3] | n/a |
| Own jar | 1.53 MB (shades JUEL + jsoup) | 335 KB | n/a |
| Runtime deps (compile scope) | 17 direct: slf4j-api, guava, javassist, re2j, commons-lang3, commons-net, java-ipv6, findbugs `annotations`, jackson-annotations/-core/-databind/-dataformat-yaml/-datatype-jdk8, big-math, error_prone_annotations, immutables-exceptions, hubspot `algebra` [1]; plus transitive snakeyaml (via jackson-yaml), guava's failureaccess/jsr305/checker-qual/j2objc, derive4j-annotation, jcip, jsr305 | 2: unbescape 1.1.6, slf4j-api 2.0.18. caffeine and servlet APIs are `optional` [3] | n/a |
| Total footprint | **~9.6 MB in ≥19 jars** (sum of sized jars; small transitive jars not counted) | **~580 KB in 3 jars** | n/a |
| Licence notes on deps | `com.google.code.findbugs:annotations:3.0.1` is **LGPL**; javassist MPL/LGPL/Apache tri-licence [8] | all Apache/MIT/BSD | n/a |
| Activity | Commits 2026-11-05; ~3–4 releases/yr; 149 open issues [6] | Commits 2026-10-28; 20 open issues [6] | Last commit 2020-05-22 — dead |

Also considered and rejected: jangod (abandoned predecessor of Jinjava and Carrot), Maven Central
artifacts matching "jinja" (`portent jinja` 2020, `krazo-jinja2` 2022 — a Krazo/Jakarta MVC adapter,
`jinja4ant` 2016, `jikkou-template-jinja` — an application module, not a library) [9]. No other
maintained pure-Java Jinja2 implementation was found.

## Jinja2 compatibility

| Feature | Jinjava 2.8.5 | Pebble 4.1.2 |
|---|---|---|
| Delimiters `{{ }}` `{% %}` `{# #}` | yes | yes |
| Comparisons `>`, `==`, `and/or/not` | yes (JUEL extended) | yes |
| `in` / `not in` | yes (`CollectionMembershipOperator`, `CollectionNonMembershipOperator`) [7] | **no**; uses Twig-style `contains` operator [10] |
| Conditional expression | Jinja `a if c else b` (not verified by test) | **`c ? a : b`** (Twig/Java style) [10] |
| `~` concatenation | yes | yes |
| Indexed access `files[0]`, `map.key`, `map['k']` | yes | yes |
| List/dict literals | yes (`AstList`, `AstDict`, `AstTuple`) | yes |
| Python string methods (`endswith`, `startswith`, `lower()` …) | **no.** Method calls go to the *Java* object, so `path.endsWith('.py')` works but `path.endswith('.py')` fails; no "endswith" anywhere in source [7] | **no.** Same: Java method calls only |
| `is defined` / `is undefined` | yes (≈45 tests in `lib/exptest`, incl. `defined`, `undefined`, `none`, `string`, `number`, `mapping`, `sequence`, `iterable`) [7] | `defined` exists in code (not in docs), plus `empty`, `even`, `odd`, `iterable`, `map`, `null` only [7-pebble] |
| Filters | ~98 incl. Jinja's `default`, `join`, `map`, `select`, `selectattr`, `rejectattr`, `groupby`, `dictsort`, `tojson`, `replace`, `int`, `list`, `sort`, `unique`, `truncate`, `indent` | ~26: `abbreviate abs capitalize date default first format join last lower numberformat slice sort rsort reverse title trim upper urlencode length split merge base64… sha256 nl2br` — no `map`/`select*`/`groupby`/`tojson`; `replace` takes a **map** of placeholders (differs from Jinja) [10] |
| `{% set %}` | yes (`SetTag`) | yes |
| `for` loops | yes; `loop.index` 1-based, `index0`, `revindex`, `break`/`continue` (2.7.4) | yes, but **`loop.index` is zero-based** (Jinja: 1-based); no `index0`; `{% else %}` supported [10] |
| `if/elif/else`, macros, include, import, extends | yes | yes (`elseif`, macros, include, import, from, extends, embed) |
| Whitespace control `{%- -%}` | yes; `trimBlocks`, `lstripBlocks`, `keepTrailingNewline` (2.8.4) config [7] | `{{- -}}` / `{%- -%}` yes; first newline after a tag dropped (`newLineTrimming`); no lstrip option [10] |
| Undefined handling | default: undefined → empty (and errors collected, not thrown); `failOnUnknownTokens(true)` throws `UnknownTokenException` on null expression result; feature `OUTPUT_UNDEFINED_VARIABLES_ERROR` (2.7.3) [7] | default: undefined → empty and null-safe; `strictVariables(true)` throws [10] |
| Error reporting | `render()` throws `FatalTemplateErrorsException` only for FATAL errors; `renderForResult()` returns errors list, never throws [7] | exceptions |

## Sandboxing (can templates call arbitrary Java methods?)

Both let templates call **public Java methods** on any object in the context. Both ship a
**denylist** by default:

- **Jinjava** `JinjavaBeanELResolver`: blocks methods named `class clone hashCode getClass
  getDeclaringClass forName notify notifyAll wait readValueAs`, the property `class`, and any object of
  `java.lang.reflect.*`, `com.fasterxml.jackson.databind.*`, `Class`, `ClassLoader`, `Thread`, `Method`,
  `Field`, `Constructor` … Extra names via `JinjavaConfig.withRestrictedMethods/withRestrictedProperties`;
  `withReadOnlyResolver`; a fully custom `ELResolver` via `withElResolver` [7]. No allowlist out of the
  box; an allowlist means writing your own ELResolver. Changelog shows repeated fixes in this area
  (2.7.5/2.8.1/2.8.3 "Disallow accessing properties on restricted classes") — a sign the denylist is
  being patched reactively [7].
- **Pebble**: `MethodAccessValidator` interface, default `BlacklistMethodAccessValidator` (blocks
  `getClass wait notify notifyAll` and receivers `Class Runtime Thread ThreadGroup System
  AccessibleObject`); `NoOpMethodAccessValidator` allows all. `PebbleEngine.Builder.methodAccessValidator(...)`
  takes any implementation, so an **allowlist or deny-all** is a one-class change [7-pebble].

With plain `Map`/`List`/`String`/`Long` data and an allowlist validator, Pebble can be confined to
data access plus registered filters/tests/functions.

## Custom loaders (Template Search Path)

- Jinjava: `ResourceLocator` interface; `setResourceLocator(...)`, `CascadingResourceLocator`,
  `FileLocator`, `ClasspathResourceLocator` (default loads anything on the classpath; 2.8.5 confines
  both to their root and rejects `..` and absolute paths) [7].
- Pebble: `Loader<T>` interface (`getReader`, `resolveRelativePath`, `createCacheKey`,
  `resourceExists`), `DelegatingLoader` for ordered search, `FileLoader`, `ClasspathLoader`,
  `StringLoader`, `MemoryLoader` [7-pebble].

Both render against `Map<String, Object>` contexts; `Map` keys resolve via `.key` and `['key']`,
lists via `[i]`.

## Assessment

- **Jinjava** is the only maintained Java engine that aims at Jinja semantics (1-based loop vars,
  `in`, Python-style conditional, large Jinja filter/test set). But it brings ~9.6 MB and ~20+ jars
  (Guava, Jackson, Javassist, commons-net, an LGPL annotations jar), requires Java 17 (fine for
  this project's Java 21), and its sandbox is a denylist. It still does not provide Python string
  methods like `endswith`.
- **Pebble** is small (3 jars, ~580 KB, BSD, Java 8) with a clean pluggable sandbox and loaders, but
  it is a **Twig dialect**, not Jinja: zero-based `loop.index`, no `in`, `?:` instead of `if/else`,
  a much smaller filter set and a different `replace`. Templates that *look* like Jinja would
  silently behave differently — the worst failure mode for "Jinja2-compatible".
- Neither offers `str.endswith`; with either engine the example `file.path.endswith('.py')` needs a
  custom extension (e.g. wrapping strings or registering an `endswith` test/filter/function).

## Recommendation

1. Neither library meets "Jinja2-compatible + whitelist-friendly". Jinjava's dependency tree
   contradicts the whitelist policy; Pebble's dialect contradicts the compatibility requirement.
2. Preferred: **a JDK-only, in-house Jinja2 subset** sized to what `at-task`/`at-template` need
   (expressions with comparisons/boolean ops/`in`/`~`, attribute and index access, a small set of
   tests and filters, `set`, `for`/`if`, whitespace control, strict undefined), evaluated against
   plain `Map`/`List` with **no reflective method calls** — the sandbox question disappears, and
   string helpers like `endswith` become explicit built-ins. Define the subset in a spec and test it
   against Jinja2's documented semantics.
3. If an external engine is required: **Jinjava** is the only credible Jinja-semantics option;
   it would need a whitelist exception for its whole tree, a restrictive custom `ELResolver`, and
   `failOnUnknownTokens`. Pebble is only appropriate if the project accepts a Twig dialect and
   documents the differences.

## Not verified

- Behaviour was read from source/docs; no template was executed with either engine.
- Jinjava's `a if c else b` and Jinja-style scoping of `set` inside `for` (Jinja does not leak loop
  assignments) were not tested.
- Exact total size and complete transitive list for Jinjava (small transitive jars such as
  failureaccess, checker-qual, j2objc, derive4j-annotation, jcip were not sized; dependency
  mediation not resolved with Maven).
- Carrot's licence; whether any non-public or very new Java Jinja port exists beyond the Maven
  Central and web searches done.
- GraalPy running real Jinja2 on the JVM was not evaluated (far outside the dependency constraints).

## Sources

1. Jinjava 2.8.5 POM — https://repo1.maven.org/maven2/com/hubspot/jinjava/jinjava/2.8.5/jinjava-2.8.5.pom
2. Jinjava 2.8.5 jar (MANIFEST, class file version, size) — https://repo1.maven.org/maven2/com/hubspot/jinjava/jinjava/2.8.5/jinjava-2.8.5.jar
3. Pebble 4.1.2 POM and jar — https://repo1.maven.org/maven2/io/pebbletemplates/pebble/4.1.2/
4. Carrot maven-metadata — https://repo1.maven.org/maven2/au/com/codeka/carrot/maven-metadata.xml
5. Pebble parent POM (licence, `java.version` 1.8) — https://repo1.maven.org/maven2/io/pebbletemplates/pebble-project/4.1.2/pebble-project-4.1.2.pom
6. GitHub REST API: `repos/HubSpot/jinjava`, `repos/PebbleTemplates/pebble`, `repos/codeka/carrot` (+ `/commits`), queried 2026-11-06
7. Jinjava source at tag `jinjava-2.8.5` — https://github.com/HubSpot/jinjava/tree/jinjava-2.8.5 (`README.md`, `CHANGES.md`, `JinjavaConfig.java`, `el/ext/JinjavaBeanELResolver.java`, `el/ExpressionResolver.java`, `Jinjava.java`, `lib/exptest`, `lib/filter`, `lib/tag`)
   7-pebble. Pebble source at tag `v4.1.2` — https://github.com/PebbleTemplates/pebble/tree/v4.1.2 (`PebbleEngine.java`, `attributes/methodaccess/*`, `extension/core/CoreExtension.java`, `loader/Loader.java`)
8. Dependency POMs on Maven Central: `com.google.code.findbugs:annotations:3.0.1`, `org.javassist:javassist:3.30.2-GA`, `org.unbescape:unbescape:1.1.6.RELEASE`, `ch.obermuhlner:big-math:2.0.0`, `com.hubspot:algebra:1.5`, `com.google.guava:guava:33.3.1-jre`, `com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.20.1`
9. Maven Central search `q=jinja` — https://search.maven.org/solrsearch/select?q=jinja
10. Pebble docs at tag `v4.1.2`: `docs/src/orchid/resources/wiki/` (`tag/for.md`, `operator/others.md`, `operator/contains.md`, `filter/replace.md`, `guide/basic-usage.md`, `changelog/v4_1_2.md`) — also published at https://pebbletemplates.io/wiki/
