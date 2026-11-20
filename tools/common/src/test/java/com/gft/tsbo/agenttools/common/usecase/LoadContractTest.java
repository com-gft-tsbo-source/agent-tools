package com.gft.tsbo.agenttools.common.usecase;

import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.contract.Flag;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadContractTest {

    private final LoadContract loader = new LoadContract(new SnakeYamlCodec());

    private static String resource(String name) throws IOException {
        try (var in = LoadContractTest.class.getClassLoader().getResourceAsStream(name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void loadsAContractWithLocalRefsAndPathLevelParameters() throws IOException {
        var contract = loader.load(resource("contracts/sample.yaml"), "sample.yaml");

        assertEquals("sample", contract.tool());
        assertEquals(List.of("at-sample", "at-sample-admin"), contract.executables());
        assertEquals(List.of("item.add", "item.list", "purge", "item.check", "verify", "note", "sketch",
                "item.find", "run"),
                contract.operations().stream().map(op -> op.id()).toList());
        var add = contract.operation("item.add").orElseThrow();
        assertEquals("group", add.pathParameters().get(0).name());
        assertEquals(List.of("revision", "dry-run", "title", "tags", "weight", "label", "meta.owner.name"),
                Flag.of(add).stream().map(Flag::name).toList());
        assertEquals(List.of("item.list"), contract.operationsOf("at-sample-admin").stream()
                .map(op -> op.id()).filter(id -> id.startsWith("item")).toList());
    }

    @Test
    void jsonContractsLoadToo() {
        var json = """
                {"openapi": "3.0.3", "info": {"title": "J", "version": "1", "x-tool": "j"},
                 "tags": [{"name": "at-j"}],
                 "paths": {"/x": {"get": {"operationId": "x.show", "tags": ["at-j"],
                   "responses": {"200": {"description": "ok", "content": {"application/json": {}}},
                                 "default": {"description": "problem"}}}}}}
                """;

        assertEquals("x.show", loader.load(json, "j.json").operations().get(0).id());
    }

    @Test
    void rejectsABrokenContractListingEveryViolation() throws IOException {
        var e = assertThrows(InvalidContractException.class,
                () -> loader.load(resource("contracts/broken.yaml"), "broken.yaml"));

        var message = e.getMessage();
        assertTrue(message.startsWith("Contract broken.yaml is invalid:"), message);
        List.of(
                "Operation 'Thing_Get' (GET /things/{id}): operationId must be dot-separated kebab-case words",
                "query parameter 'help' maps to the reserved global flag '--help'",
                "path segment '{id}' has no path parameter",
                "Operation 'thing' (POST /things): tag 'at-elsewhere' is not an executable the contract declares",
                "Operation 'thing' (POST /things): has no 'default' (problem details) error response",
                "body field 'name' and query parameter 'name' both map to '--name'",
                "'at-broken thing' (operation 'thing') is a command and also the group prefix of 'at-broken thing export'",
                "response 200 has non-JSON content 'text/csv' but the operation has no x-cli-stream",
                "x-cli-text 'csv' must name a property of the 200 JSON response",
                "x-cli-lines 'rows' needs the 200 JSON response of an operation that does not stream",
                "x-cli-objects must be true, on an operation that does not stream",
                "Operation 'other' (GET /other): x-cli-fence 'mermaid' needs an x-cli-text"
        ).forEach(expected -> assertTrue(message.contains(expected), () -> "missing: " + expected + "\n" + message));
        assertEquals(12, e.violations().size(), message);
    }

    @Test
    void rejectsUnresolvableAndRemoteRefs() {
        var yaml = """
                openapi: 3.1.0
                info: {title: R, version: '1', x-tool: r}
                tags: [{name: at-r}]
                paths:
                  /r:
                    get:
                      operationId: r
                      tags: [at-r]
                      responses:
                        '200': {$ref: '#/components/responses/Missing'}
                        default: {$ref: 'other.yaml#/Problem'}
                """;

        var e = assertThrows(InvalidContractException.class, () -> loader.load(yaml, "r.yaml"));

        assertTrue(e.getMessage().contains("$ref '#/components/responses/Missing' points to nothing"), e.getMessage());
        assertTrue(e.getMessage().contains("$ref 'other.yaml#/Problem' is not local"), e.getMessage());
    }

    private static final String TWO_EXECUTABLES = """
            openapi: 3.1.0
            info: {title: D, version: '1', x-tool: doc}
            tags: [{name: at-doc}, {name: at-spec}]
            paths:
            %s
            """;

    private static String op(String path, String id, String tags) {
        return """
                  %s:
                    get:
                      operationId: %s
                      tags: [%s]
                      responses:
                        '200': {description: ok, content: {application/json: {}}}
                        default: {description: problem}
                """.formatted(path, id, tags);
    }

    @Test
    void anOperationLedByTheExecutableNameDropsThatWordThere() {
        var contract = loader.load(TWO_EXECUTABLES.formatted(op("/documents", "list", "at-doc")
                + op("/specs", "spec.list", "at-spec") + op("/specs/x", "spec.x.show", "at-spec, at-doc")), "d.yaml");

        assertEquals(List.of(List.of("list")), contract.operationsOf("at-spec").stream()
                .filter(o -> o.id().equals("spec.list")).map(o -> o.words()).toList());
        assertEquals(List.of(List.of("x", "show")), contract.operationsOf("at-spec").stream()
                .filter(o -> o.id().equals("spec.x.show")).map(o -> o.words()).toList());
        assertEquals(List.of(List.of("spec", "x", "show")), contract.operationsOf("at-doc").stream()
                .filter(o -> o.id().equals("spec.x.show")).map(o -> o.words()).toList());
        assertEquals(List.of("spec", "list"), contract.operation("spec.list").orElseThrow().words());
    }

    @Test
    void commandWordsMustBeUniqueWithinEachExecutable() {
        var e = assertThrows(InvalidContractException.class, () -> loader.load(TWO_EXECUTABLES.formatted(
                op("/documents", "list", "at-doc, at-spec") + op("/specs", "spec.list", "at-spec")
                        + op("/a", "show", "at-spec") + op("/b", "spec.show.all", "at-spec")), "d.yaml"));

        assertTrue(e.getMessage().contains("Operations 'list' and 'spec.list' are both 'at-spec list'"),
                e.getMessage());
        assertTrue(e.getMessage().contains("'at-spec show' (operation 'show') is a command and also the group "
                + "prefix of 'at-spec show all' (operation 'spec.show.all')"), e.getMessage());
        assertEquals(2, e.violations().size(), e.getMessage());
    }

    @Test
    void cliValuesNameAKebabCaseList() {
        var yaml = TWO_EXECUTABLES.formatted("""
                  /a:
                    get:
                      operationId: a
                      tags: [at-doc]
                      parameters:
                        - {name: x, in: query, x-cli-values: Doc Types, schema: {type: string}}
                        - {name: y, in: query, x-cli-values: doc-types, schema: {type: string}}
                      responses:
                        '200': {description: ok, content: {application/json: {}}}
                        default: {description: problem}
                """);

        var e = assertThrows(InvalidContractException.class, () -> loader.load(yaml, "d.yaml"));

        assertTrue(e.getMessage().contains("parameter 'x' has x-cli-values 'Doc Types'; it must be a kebab-case name"),
                e.getMessage());
        assertEquals(1, e.violations().size(), e.getMessage());
    }

    @Test
    void theRestParameterIsOneArrayQueryParameterPerOperation() {
        var yaml = TWO_EXECUTABLES.formatted("""
                  /a/{x}:
                    get:
                      operationId: a
                      tags: [at-doc]
                      parameters:
                        - {name: x, in: path, required: true, x-cli-rest: true, schema: {type: array}}
                        - {name: y, in: query, x-cli-rest: true, schema: {type: string}}
                        - {name: z, in: query, x-cli-rest: true, schema: {type: array}}
                      responses:
                        '200': {description: ok, content: {application/json: {}}}
                        default: {description: problem}
                """);

        var e = assertThrows(InvalidContractException.class, () -> loader.load(yaml, "d.yaml"));

        assertTrue(e.getMessage().contains("path parameter 'x' has x-cli-rest; only a query parameter "
                + "with an array schema may"), e.getMessage());
        assertTrue(e.getMessage().contains("query parameter 'y' has x-cli-rest; only a query parameter "
                + "with an array schema may"), e.getMessage());
        assertTrue(e.getMessage().contains("more than one parameter has x-cli-rest"), e.getMessage());
    }

    @Test
    void rejectsAContractWithoutExecutables() {
        var yaml = "openapi: 3.1.0\ninfo: {title: N, version: '1', x-tool: n}\npaths: {}\n";

        var e = assertThrows(InvalidContractException.class, () -> loader.load(yaml, "n.yaml"));

        assertTrue(e.getMessage().contains("declares no executable"), e.getMessage());
    }

    @Test
    void malformedStructureIsReportedNotThrown() {
        var yaml = "openapi: 3.1.0\ninfo: {title: M, version: '1', x-tool: m}\ntags: [at-m]\npaths: [oops]\n";

        var e = assertThrows(InvalidContractException.class, () -> loader.load(yaml, "m.yaml"));

        assertTrue(e.getMessage().contains("must be a mapping with a 'name', found 'at-m'"), e.getMessage());
        assertTrue(e.getMessage().contains("'paths' must be a mapping"), e.getMessage());
    }

    @Test
    void kebabCase() {
        assertEquals("page-size", Flag.kebab("pageSize"));
        assertEquals("page-size", Flag.kebab("page_size"));
        assertEquals("if-match", Flag.kebab("If-Match"));
        assertEquals("id", Flag.kebab("ID"));
    }
}
