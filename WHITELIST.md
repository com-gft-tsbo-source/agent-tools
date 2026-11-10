# Whitelist

The only external libraries a Tool may depend on. Versions are kept only in the parent `pom.xml` (`dependencyManagement` / `pluginManagement`). The maven-enforcer `bannedDependencies` rule mirrors the two library lists, so the build fails on anything not listed here, transitive dependencies included.

> Status: proposed in [Initial whitelist](architecture/roadmap/tickets/002-initial-whitelist.md). The human confirms it as the first item of the P0 review.

To add an entry: agree it with the human, then list it here and in the enforcer `includes`, and pin its version in the parent POM.

## Runtime libraries

| Library | Coordinates | Licence | Used for |
|---|---|---|---|
| snakeyaml-engine | `org.snakeyaml:snakeyaml-engine` | Apache-2.0 | YAML 1.2 (core schema): frontmatter, contracts, configuration |
| commonmark-java | `org.commonmark:commonmark` | BSD-2-Clause | Markdown bodies of Documents |
| Gson | `com.google.code.gson:gson` | Apache-2.0 | JSON, behind the `JsonCodec` port |
| Error Prone annotations | `com.google.errorprone:error_prone_annotations` | Apache-2.0 | transitive dependency of Gson only |

## Test libraries (scope `test`)

| Library | Coordinates | Licence |
|---|---|---|
| JUnit 5 (Jupiter, Platform) | `org.junit.jupiter:*`, `org.junit.platform:*` (via `org.junit:junit-bom`) | EPL-2.0 |
| opentest4j | `org.opentest4j:opentest4j` | Apache-2.0 |
| API Guardian | `org.apiguardian:apiguardian-api` | Apache-2.0 |

## Maven build plugins

Plugins never reach `dist/`. They are listed so the build stays reviewable. The enforcer's `requirePluginVersions` rule makes the build fail when a plugin version is not pinned.

| Plugin | Used for |
|---|---|
| `maven-clean-plugin` | `target/`, and `dist/` before each assembly |
| `maven-resources-plugin` | resources, and copying `prompts/` to `dist/prompts/` |
| `maven-compiler-plugin` | Java 21 (`release 21`, `-Xlint:all`) |
| `maven-surefire-plugin` | JUnit 5 tests |
| `maven-jar-plugin` | jars with `Implementation-Version` (shown by `--version`); `common`'s test-jar |
| `maven-install-plugin`, `maven-deploy-plugin`, `maven-site-plugin` | default lifecycle, pinned only |
| `maven-enforcer-plugin` | this Whitelist, Java 21, Maven ≥ 3.9 |
| `maven-dependency-plugin` | copying Tool and Whitelist jars to `dist/lib/` |
| `org.codehaus.mojo:exec-maven-plugin` | generating the launchers in `dist/bin/` from `bin/` |
