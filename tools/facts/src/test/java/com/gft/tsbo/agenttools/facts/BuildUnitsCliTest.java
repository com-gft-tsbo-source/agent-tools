package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.document.EvidenceAnchor;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The build units of a Scan, the files they contain and what they depend on, per build system. */
class BuildUnitsCliTest {

    @TempDir
    Path dir;

    private ScanWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScanWorkspace(dir);
    }

    @Test
    void mavenModulesParentsAndDependencies() throws IOException {
        ws.file("legacy/pom.xml", """
                <?xml version="1.0" encoding="ISO-8859-1"?>
                <project xmlns="http://maven.apache.org/POM/4.0.0">
                  <groupId>org.demo</groupId>
                  <artifactId>demo</artifactId>
                  <version>1.2</version>
                  <properties><core.name>core</core.name><app.dir>app</app.dir></properties>
                  <modules>
                    <module>core</module>
                    <module>${app.dir}</module>
                    <module>gone</module>
                  </modules>
                  <profiles><profile><modules>
                    <module>tools/pom.xml</module>
                  </modules></profile></profiles>
                </project>
                """)
                .file("legacy/core/pom.xml", """
                <project>
                  <parent>
                    <groupId>org.demo</groupId>
                    <artifactId>demo</artifactId>
                    <version>1.2</version>
                  </parent>
                  <artifactId>core</artifactId>
                </project>
                """)
                .file("legacy/app/pom.xml", """
                <project>
                  <parent>
                    <groupId>org.demo</groupId>
                    <artifactId>demo</artifactId>
                    <version>1.2</version>
                  </parent>
                  <artifactId>app</artifactId>
                  <version>${project.parent.version}-app</version>
                  <dependencies>
                    <dependency>
                      <groupId>${project.groupId}</groupId>
                      <artifactId>${core.name}</artifactId>
                      <version>${project.version}</version>
                    </dependency>
                    <dependency><groupId>org.demo</groupId><artifactId>core</artifactId><type>test-jar</type></dependency>
                    <dependency><groupId>junit</groupId><artifactId>junit</artifactId></dependency>
                    <dependency><groupId>org.other</groupId><artifactId>core</artifactId></dependency>
                  </dependencies>
                </project>
                """)
                .file("legacy/tools/pom.xml", """
                <project><groupId>org.demo</groupId><artifactId>tools</artifactId><version>${unknown}</version></project>
                """)
                .file("legacy/app/src/App.java", "class App {}\n").file("legacy/doc/x.txt", "x\n");

        var result = ws.scan();

        assertEquals(List.of(), result.get("warnings"));
        assertEquals(4L, result.get("build-units"));
        assertEquals("""
                app/pom.xml -dependency-> core/pom.xml @12
                app/pom.xml -parent-> pom.xml @4
                core/pom.xml -parent-> pom.xml @4
                pom.xml -module-> app/pom.xml @9
                pom.xml -module-> core/pom.xml @8
                pom.xml -module-> tools/pom.xml @13""", ws.dependencies());
        assertEquals("app", ws.entity("build-unit:legacy/app/pom.xml").get("name"));
        assertEquals(Map.of("build-system", "maven", "directory", "legacy/app", "version", "1.2-app"),
                ws.attrs("build-unit:legacy/app/pom.xml"));
        assertEquals("1.2", ws.attrs("build-unit:legacy/core/pom.xml").get("version"), "the parent's");
        assertEquals("${unknown}", ws.attrs("build-unit:legacy/tools/pom.xml").get("version"));

        assertEquals(List.of("file:legacy/app/pom.xml", "file:legacy/app/src/App.java"),
                ws.contained("build-unit:legacy/app/pom.xml"));
        assertEquals(List.of("file:legacy/doc/x.txt", "file:legacy/pom.xml"),
                ws.contained("build-unit:legacy/pom.xml"), "not the files of its modules");

        var module = ws.relations().stream().filter(r -> "8".equals(r.get("lines"))).findFirst().orElseThrow();
        assertEquals(EvidenceAnchor.hash(Files.readAllBytes(ws.root.resolve("legacy/pom.xml")), "8").orElseThrow(),
                module.get("hash"), "an Evidence Anchor as it is");
        assertEquals("legacy/pom.xml", module.get("path"));
    }

    @Test
    void npmWorkspacesAndDependencies() throws IOException {
        ws.file("legacy/package.json", """
                {
                  "name": "root", "version": "1.0.0",
                  "workspaces": [
                    "packages/*",
                    "!packages/old"
                  ]
                }
                """)
                .file("legacy/packages/ui/package.json", """
                {
                  "name": "@demo/ui",
                  "dependencies": {
                    "react": "^18.0.0",
                    "@demo/util": "workspace:*"
                  },
                  "devDependencies": {
                    "extra": "file:../../extra"
                  }
                }
                """)
                .file("legacy/packages/util/package.json", "\uFEFF{\"name\": \"@demo/util\", \"version\": \"0.1.0\"}")
                .file("legacy/packages/old/package.json", "{\"version\": \"0.0.1\"}")
                .file("legacy/extra/package.json",
                        "{\"name\": \"extra\", \"workspaces\": {\"packages\": [\"../packages/old\"]}}")
                .file("legacy/node_modules/react/package.json", "{\"name\": \"react\"}");

        assertEquals(List.of(), ws.scan().get("warnings"));
        assertEquals("""
                extra/package.json -workspace-> packages/old/package.json @1
                package.json -workspace-> packages/ui/package.json @4
                package.json -workspace-> packages/util/package.json @4
                packages/ui/package.json -dependency-> extra/package.json @8
                packages/ui/package.json -dependency-> packages/util/package.json @5""", ws.dependencies());
        assertEquals("@demo/ui", ws.entity("build-unit:legacy/packages/ui/package.json").get("name"));
        assertEquals("old", ws.entity("build-unit:legacy/packages/old/package.json").get("name"),
                "without a declared name, the directory's");
        assertEquals("0.1.0", ws.attrs("build-unit:legacy/packages/util/package.json").get("version"));
    }

    @Test
    void cargoWorkspacesAndPathDependencies() throws IOException {
        ws.file("legacy/Cargo.toml", """
                [workspace]
                members = [
                  "crates/*", # all of them
                  "tool",
                ]
                exclude = ["crates/old"]

                [workspace.dependencies]
                base = { path = "crates/base" }
                """)
                .file("legacy/crates/base/Cargo.toml", "[package]\nname = \"base\"\nversion = \"0.2.0\"\n")
                .file("legacy/crates/old/Cargo.toml", "[package]\nname = 'old'\nversion.workspace = true\n")
                .file("legacy/tool/Cargo.toml", """
                [package]
                name = "tool"  # "quoted"
                description = \"""
                name = "not this"
                \"""

                [dependencies]
                serde = { version = "1", features = ["derive"] }
                base = { workspace = true }

                [target.'cfg(unix)'.dev-dependencies.old]
                version = "1"
                path = "../crates/old"
                """);

        assertEquals(List.of(), ws.scan().get("warnings"));
        assertEquals("""
                Cargo.toml -workspace-> crates/base/Cargo.toml @3
                Cargo.toml -workspace-> tool/Cargo.toml @4
                tool/Cargo.toml -dependency-> crates/base/Cargo.toml @9
                tool/Cargo.toml -dependency-> crates/old/Cargo.toml @13""", ws.dependencies());
        assertEquals("tool", ws.entity("build-unit:legacy/tool/Cargo.toml").get("name"));
        assertEquals("0.2.0", ws.attrs("build-unit:legacy/crates/base/Cargo.toml").get("version"));
    }

    @Test
    void goReplacesAndCsprojReferences() throws IOException {
        ws.file("legacy/go/a/go.mod", """
                module example.com/a // the main one

                require example.com/b v1.0.0

                replace (
                    example.com/b v1.0.0 => ../b
                    example.com/c => example.com/d v1.1.0
                )
                """)
                .file("legacy/go/b/go.mod", "module example.com/b\nreplace example.com/a => ../a\n")
                .file("legacy/net/App/App.csproj", """
                <Project Sdk="Microsoft.NET.Sdk">
                  <PropertyGroup><AssemblyName>Demo.App</AssemblyName><Version>3.0</Version></PropertyGroup>
                  <ItemGroup>
                    <ProjectReference Include="..\\lib\\Lib.csproj" />
                  </ItemGroup>
                </Project>
                """)
                .file("legacy/net/Lib/Lib.csproj",
                        "<Project xmlns=\"http://schemas.microsoft.com/developer/msbuild/2003\"/>")
                .file("legacy/net/All.sln", "Project(\"{X}\") = \"App\", \"App\\App.csproj\"\n");

        assertEquals(List.of(), ws.scan().get("warnings"));
        assertEquals("""
                go/a/go.mod -replace-> go/b/go.mod @6
                go/b/go.mod -replace-> go/a/go.mod @2
                net/App/App.csproj -project-reference-> net/Lib/Lib.csproj @4""", ws.dependencies());
        assertEquals("example.com/a", ws.entity("build-unit:legacy/go/a/go.mod").get("name"));
        assertEquals("Demo.App", ws.entity("build-unit:legacy/net/App/App.csproj").get("name"));
        assertEquals(Map.of("build-system", "dotnet", "directory", "legacy/net"),
                ws.attrs("build-unit:legacy/net/All.sln"));
    }

    @Test
    void theOtherManifestsGiveUnitsWithoutDependencies() throws IOException {
        ws.file("legacy/py/pyproject.toml", "[project]\nname = \"demo\"\nversion = \"2.0\"\n")
                .file("legacy/py/setup.py", "from setuptools import setup\n")
                .file("legacy/poetry/pyproject.toml", "[tool.poetry]\nname = \"verse\"\n")
                .file("legacy/c/CMakeLists.txt", "# project(no)\nproject(engine\n  VERSION 1.4 LANGUAGES C)\n")
                .file("legacy/c/Makefile", "all:\n").file("legacy/c/main.c", "")
                .file("legacy/g/build.gradle", "").file("legacy/k/build.gradle.kts", "");

        ws.scan();

        assertEquals("", ws.dependencies());
        assertEquals(List.of("engine", "c", "g", "k", "verse", "demo", "py"), ws.entities().stream()
                .filter(e -> e.get("kind").equals("build-unit")).map(e -> e.get("name")).toList());
        assertEquals("1.4", ws.attrs("build-unit:legacy/c/CMakeLists.txt").get("version"));
        for (var manifest : List.of("CMakeLists.txt", "Makefile")) {
            assertEquals(List.of("file:legacy/c/CMakeLists.txt", "file:legacy/c/Makefile", "file:legacy/c/main.c"),
                    ws.contained("build-unit:legacy/c/" + manifest), "both units of the directory have its files");
        }
    }

    @Test
    void theConfigurationAddsManifestsAndReplacesBuiltInOnes() throws IOException {
        ws.file("legacy/a/A.vcxproj", "").file("legacy/b/pom.xml", "no XML at all").file("legacy/b/x.c", "")
                .config("facts: {manifests: {'*.vcxproj': msbuild, pom.xml: old-maven}}\n");

        assertEquals(List.of(), ws.scan().get("warnings"), "a unit the configuration names is not read");
        assertEquals("msbuild", ws.attrs("build-unit:legacy/a/A.vcxproj").get("build-system"));
        assertEquals("a", ws.entity("build-unit:legacy/a/A.vcxproj").get("name"));
        assertEquals("old-maven", ws.attrs("build-unit:legacy/b/pom.xml").get("build-system"));
        assertEquals(List.of("file:legacy/b/pom.xml", "file:legacy/b/x.c"),
                ws.contained("build-unit:legacy/b/pom.xml"));

        ws.config("facts: {manifests: {a/pom.xml: maven}}\n");
        assertTrue(ws.refused(2).contains("facts.manifests 'a/pom.xml'"));
    }

    @Test
    void aManifestThatCannotBeReadKeepsItsUnitWithAWarning() throws IOException {
        ws.file("legacy/pom.xml", "<project><modules><module>a</module></modules>")
                .file("legacy/a/pom.xml", "<project><artifactId>a</artifactId></project>")
                .file("legacy/js/package.json", "[1]");

        var warnings = (List<?>) ws.scan().get("warnings");

        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.toString().startsWith("legacy/pom.xml cannot be read")));
        assertEquals(List.of("legacy/a/pom.xml", "legacy/js/package.json", "legacy/pom.xml"), ws.ids("build-unit"));
        assertEquals("legacy", ws.entity("build-unit:legacy/pom.xml").get("name"));
        assertEquals("", ws.dependencies());
    }

    @Test
    void anExternalEntityInAManifestIsNotRead() throws IOException {
        ws.file("secret.txt", "top-secret").file("legacy/pom.xml", "<!DOCTYPE project [<!ENTITY x SYSTEM \""
                + ws.root.resolve("secret.txt").toUri() + "\">]><project><artifactId>&x;</artifactId></project>");

        ws.scan();

        assertTrue(ws.entities().stream().noneMatch(e -> e.toString().contains("top-secret")));
    }

    @Test
    void aNameSeveralUnitsShareGivesAWarningAndNoRelation() throws IOException {
        ws.file("legacy/a/package.json", "{\"name\": \"lib\"}").file("legacy/b/package.json", "{\"name\": \"lib\"}")
                .file("legacy/c/package.json", "{\"dependencies\": {\"lib\": \"1\"}}");

        assertEquals(List.of("legacy/c/package.json names 'lib', which several build units are called, so it gets no "
                + "depends-on for it: legacy/a/package.json, legacy/b/package.json"), ws.scan().get("warnings"));
        assertEquals("", ws.dependencies());
    }

    @Test
    void parentsInACircleEndTheScanNormally() throws IOException {
        ws.file("legacy/a/pom.xml", "<project><parent><groupId>g</groupId><artifactId>b</artifactId>"
                + "<relativePath>../b</relativePath></parent><artifactId>a</artifactId><version>${v}</version></project>")
                .file("legacy/b/pom.xml", "<project><parent><groupId>g</groupId><artifactId>a</artifactId>"
                + "<relativePath>../a</relativePath></parent><artifactId>b</artifactId>"
                + "<properties><v>${v}</v></properties></project>");

        ws.scan();

        assertEquals(List.of("legacy/a/pom.xml", "legacy/b/pom.xml"), ws.ids("build-unit"));
    }
}
