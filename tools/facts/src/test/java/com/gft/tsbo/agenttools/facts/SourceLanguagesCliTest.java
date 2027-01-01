package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The shipped Extractors for Java and Python, their containers and imports (Extractors and chunks item 1). */
class SourceLanguagesCliTest {

    @TempDir
    Path dir;

    private ScanWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScanWorkspace(dir);
    }

    /** The symbols of a file as {@code <form> <key> @<lines>}, in the order of their lines. */
    private String symbols(String path) throws IOException {
        return ws.entities().stream().filter(e -> e.get("kind").equals("symbol") && e.get("path").equals(path))
                .sorted((a, b) -> Integer.compare(line(a), line(b)))
                .map(e -> ((Map<?, ?>) e.get("attrs")).get("form") + " "
                        + String.valueOf(e.get("id")).substring(("symbol:" + path + "#").length()))
                .collect(Collectors.joining("\n"));
    }

    private static int line(Map<String, Object> fact) {
        return Integer.parseInt(String.valueOf(fact.get("lines")).split("-")[0]);
    }

    /** The imports as {@code <line> <target>}. */
    private List<String> imports(String path) throws IOException {
        return ws.relations().stream().filter(r -> r.get("kind").equals("imports")
                && r.get("from").equals("file:" + path)).sorted((a, b) -> Integer.compare(line(a), line(b)))
                .map(r -> line(r) + " " + r.get("to")).toList();
    }

    @Test
    void theSymbolsOfJava() throws IOException {
        ws.file("legacy/Shop.java", """
                package com.acme;

                /** class Doc { void no() {} } */
                @Entity(name = "shop (old)") // class Comment {
                public final class Shop<T extends Comparable<T>> extends Base<T>
                        implements Runnable, Closeable {
                    private final Map<String, List<int[]>> prices = new HashMap<>();
                    static { init(); }
                    String text = "class Quoted { void no() { }";
                    String block = \"""
                        class Block { void "no"() { }
                        \""";
                    char brace = '{';

                    public Shop(String name) throws IOException {
                        super(name);
                    }

                    Shop() { this("x"); }

                    @Override
                    public void run() {
                        if (open(1)) { close(2); } else if (x) { return go(3); }
                        for (int i = 0; i < 3; i++) { throw new Error(fail(i)); }
                        try (var in = open(2)) { } catch (IOException e) { }
                        Runnable a = new Runnable() {
                            public void run() { }
                        };
                        Runnable b = new Runnable() {
                            public void run() { }
                        };
                        class Local { int size() { return 1; } }
                    }

                    // two lines
                    Shop(int... sizes) { }

                    public static void
                    main(String[] args) { }

                    protected abstract <K, V extends List<K>> Map<K, V> find(
                            @Nullable K key,
                            V... values);

                    @Text(\"""
                            void "no"() { (
                            \""")
                    int[] codes(int a) { return outer.new Inner(a); }

                    int codes(int a, int b) { return 0; }

                    enum Op implements IntOp {
                        ADD("+") { int apply(int a) { return a; } },
                        SUB { int apply(int a) { return -a; } };
                        Op(String sign) { }
                        abstract int apply(int a);
                    }

                    static class URL { URL() { } }

                    record Point(int x, int y) implements Shape {
                        Point {
                            check(x);
                        }
                        double area() { return 0; }
                    }

                    sealed interface Shape permits Point { double area(); default int no() { return 0; } }

                    @interface Mark { String value() default "x"; int[] codes() default {}; }
                }
                """).file("legacy/module-info.java", "open module com.acme.shop {\n  requires java.base;\n}\n");

        var answer = ws.scan();

        assertEquals("""
                class Shop
                constructor Shop.Shop(String name)
                constructor Shop.Shop()
                method Shop.run()
                method Shop.run().<Runnable>.run()
                method Shop.run().<Runnable#2>.run()
                class Shop.run().Local
                method Shop.run().Local.size()
                constructor Shop.Shop(int... sizes)
                method Shop.main(String[] args)
                method Shop.find( @Nullable K key, V... values)
                method Shop.codes(int a)
                method Shop.codes(int a, int b)
                enum Shop.Op
                method Shop.Op.<ADD>.apply(int a)
                method Shop.Op.<SUB>.apply(int a)
                constructor Shop.Op.Op(String sign)
                method Shop.Op.apply(int a)
                class Shop.URL
                constructor Shop.URL.URL()
                record Shop.Point
                constructor Shop.Point.Point
                method Shop.Point.area()
                interface Shop.Shape
                method Shop.Shape.area()
                method Shop.Shape.no()
                annotation Shop.Mark
                method Shop.Mark.codes()
                method Shop.Mark.value()""", symbols("legacy/Shop.java"));
        assertEquals("module com.acme.shop", symbols("legacy/module-info.java"));
        assertEquals(Map.of("form", "class", "annotations", "@Entity(name = \"shop (old)\")", "modifiers",
                "public final", "type-parameters", "<T extends Comparable<T>>", "bases",
                "extends Base<T> implements Runnable, Closeable"), ws.attrs("symbol:legacy/Shop.java#Shop"));
        assertEquals(Map.of("form", "method", "container", "Shop", "annotations", "@Override", "modifiers", "public",
                "signature", "()"), ws.attrs("symbol:legacy/Shop.java#Shop.run()"));
        assertEquals("<K, V extends List<K>>", ws.attrs("symbol:legacy/Shop.java#Shop.find( @Nullable K key, "
                + "V... values)").get("type-parameters"));
        assertEquals("run", ws.entity("symbol:legacy/Shop.java#Shop.run().<Runnable#2>.run()").get("name"));
        assertEquals("4-6", ws.entity("symbol:legacy/Shop.java#Shop").get("lines"));
        assertEquals(List.of(), answer.get("warnings"));
        assertEquals(30, ws.relations().stream().filter(r -> r.get("kind").equals("defines")).count());
    }

    @Test
    void theSymbolsOfPython() throws IOException {
        ws.file("legacy/shop.py", """
                #!/usr/bin/env python
                \"""def no(): class No:
                \"""
                import dataclasses

                @dataclasses.dataclass(frozen=True,
                                       order=(1, 2))  # class No:
                @registered
                class Order(Base, Protocol[T], metaclass=Meta):
                    '''
                def no(self): pass
                    '''
                    def __init__(self, items: list[Order], note="def no(:"):
                        self.items = {
                            "a": 1,
                        }

                # a comment without indentation
                    @property
                    async def total(self) -> dict[str, int]:
                        return sum(i for i in self.items)

                    @staticmethod
                    def of(text: str = ")") -> "Order": return Order(text)

                    class Line:
                        def __init__(self,
                                     price,  # the price (net
                        ):
                            pass

                class Empty: pass

                def f1(
                    a,
                    b=(1, 2),
                ):
                    def f2():
                        def f3(x): return x
                        return f3
                    double = lambda x, y=2: x * y
                    return f2

                def generic[T: int](x: T) -> T:
                    text = "def no(): pass"
                    return x

                type Pairs[T] = list[tuple[T, T]]
                Name: TypeAlias = str
                if DEBUG:
                    def debug(): pass
                """);

        var answer = ws.scan();

        assertEquals("""
                class Order
                method Order.__init__
                method Order.total
                method Order.of
                class Order.Line
                method Order.Line.__init__
                class Empty
                function f1
                function f1.f2
                function f1.f2.f3
                lambda f1.double
                function generic
                type Pairs
                type Name
                function debug""", symbols("legacy/shop.py"));
        assertEquals(Map.of("form", "class", "annotations",
                "@dataclasses.dataclass(frozen=True, order=(1, 2)) # class No: @registered", "bases",
                "(Base, Protocol[T], metaclass=Meta)"), ws.attrs("symbol:legacy/shop.py#Order"));
        assertEquals(Map.of("form", "method", "container", "Order", "annotations", "@property", "modifiers", "async",
                "signature", "(self) -> dict[str, int]"), ws.attrs("symbol:legacy/shop.py#Order.total"));
        assertEquals("(text: str = \")\") -> \"Order\"", ws.attrs("symbol:legacy/shop.py#Order.of").get("signature"));
        assertEquals("[T: int]", ws.attrs("symbol:legacy/shop.py#generic").get("type-parameters"));
        assertEquals("f2", ws.entity("symbol:legacy/shop.py#f1.f2").get("name"));
        assertEquals("f1.f2", ws.attrs("symbol:legacy/shop.py#f1.f2.f3").get("container"));
        assertEquals(List.of(), answer.get("warnings"));
    }

    @Test
    void bracesThatDoNotBalanceLeaveIndentation() throws IOException {
        ws.file("legacy/A.java", """
                class A {
                    void f() {
                        }
                    }
                    void g() {
                        class In { }
                    }
                }
                class B {
                    void h()
                    {
                    }
                }
                """);
        ws.scan();
        assertEquals("class A\nmethod A.f()\nmethod A.g()\nclass A.g().In\nclass B\nmethod B.h()",
                symbols("legacy/A.java"));
    }

    @Test
    void theImportsOfJava() throws IOException {
        ws.file("legacy/a/src/com/acme/App.java", """
                package com.acme;
                import com.acme.order.Order;
                import com.acme.order.Order.Line;
                import static com.acme.util.Text.trim;
                import static com.acme.util.Text.*;
                import com.acme.order.*;
                import java.util.List;
                import com.acme.only.Far;
                import com.acme.twice.Two;
                // import com.acme.util.Text;
                class App { }
                """)
                .file("legacy/a/src/com/acme/order/Order.java", "").file("legacy/b/src/com/acme/order/Order.java", "")
                .file("legacy/a/src/com/acme/util/Text.java", "").file("legacy/b/src/com/acme/only/Far.java", "")
                .file("legacy/b/src/com/acme/twice/Two.java", "").file("legacy/c/src/com/acme/twice/Two.java", "");

        var answer = ws.scan();

        assertEquals(List.of("2 file:legacy/a/src/com/acme/order/Order.java",
                "3 file:legacy/a/src/com/acme/order/Order.java", "4 file:legacy/a/src/com/acme/util/Text.java",
                "5 file:legacy/a/src/com/acme/util/Text.java", "6 directory:legacy/a/src/com/acme/order",
                "8 file:legacy/b/src/com/acme/only/Far.java"), imports("legacy/a/src/com/acme/App.java"));
        assertEquals(Map.of("imports", Map.of("unresolved", 1L, "ambiguous", 1L)), answer.get("relations-left-out"));
    }

    @Test
    void theImportsOfPython() throws IOException {
        ws.file("legacy/app/shop/cart/main.py", """
                import json, shop.money as m, os.path
                import near
                from . import lines, \\
                    totals as t
                from .lines import Line
                from .. import money
                from ..tax.rates import RATE
                from shop import money
                from shop.tax import rates
                from shop.tax.rates import (
                    RATE)
                from far.away import x
                from . import *
                text = "import near"
                def late():
                    import near
                """)
                .file("legacy/app/shop/__init__.py", "").file("legacy/app/shop/money.py", "")
                .file("legacy/app/shop/cart/__init__.py", "").file("legacy/app/shop/cart/lines.py", "from . import lines\n")
                .file("legacy/app/shop/cart/near.py", "").file("legacy/app/shop/tax/__init__.py", "")
                .file("legacy/app/shop/tax/rates.py", "").file("legacy/other/json.py", "")
                .file("legacy/other/far/away/__init__.py", "");

        var answer = ws.scan();

        var cart = "file:legacy/app/shop/cart/";
        assertEquals(List.of("1 file:legacy/app/shop/money.py", "2 " + cart + "near.py", "3 " + cart + "__init__.py",
                "3 " + cart + "lines.py", "5 " + cart + "lines.py", "6 file:legacy/app/shop/money.py",
                "7 file:legacy/app/shop/tax/rates.py", "8 file:legacy/app/shop/money.py",
                "9 file:legacy/app/shop/tax/rates.py", "10 file:legacy/app/shop/tax/rates.py",
                "12 file:legacy/other/far/away/__init__.py", "13 " + cart + "__init__.py", "16 " + cart + "near.py"),
                imports("legacy/app/shop/cart/main.py"));
        assertEquals(Map.of("imports", Map.of("unresolved", 2L, "ambiguous", 0L)), answer.get("relations-left-out"),
                "json, although a file elsewhere has its name, and os.path");
        assertEquals(List.of("1 " + cart + "__init__.py"), imports("legacy/app/shop/cart/lines.py"),
                "a file never imports itself");
    }

    @Test
    void aShippedExtractorCanBeDisabledAndReplaced() throws IOException {
        ws.file("legacy/A.java", "class A { }\n").file("legacy/a.py", "def f(): pass\n").scan();
        assertEquals(List.of("legacy/A.java#A", "legacy/a.py#f"), ws.ids("symbol"));
        assertEquals(List.of("builtin", "java", "python"), extractors());

        ws.config("facts: {disabled-extractors: [java]}\n").scan();
        assertEquals(List.of("legacy/a.py#f"), ws.ids("symbol"));
        assertEquals(List.of("builtin", "python"), extractors());

        ws.file(".agent-tools/extractors/java.json", """
                {"name": "java", "version": "mine", "kinds": [], "rules": [{"files": {"language": ["Java"]},
                 "regex": "class (?<name>\\\\w+)", "entity": {"kind": "symbol", "name": "my${name}"}}]}
                """).scan();
        assertEquals(List.of("legacy/A.java#myA", "legacy/a.py#f"), ws.ids("symbol"));
        assertEquals("java@mine", ws.entity("symbol:legacy/A.java#myA").get("extractor"));

        ws.config("");
        assertTrue(ws.refused(2).contains("the Extractor 'java' is already declared by the shipped Extractor 'java'"),
                ws.refused(2));
        ws.config("facts: {disabled-extractors: [symbols]}\n");
        assertTrue(ws.refused(2).contains("facts.disabled-extractors names 'symbols', which is none of the shipped "
                + "Extractors [java, python, javascript, c]"), ws.refused(2));
    }

    @Test
    void theSharedKindsAreTheTools() throws IOException {
        ws.file("legacy/a.txt", "").file(".agent-tools/extractors/own.json", "{\"name\": \"own\", \"version\": \"1\", "
                + "\"kinds\": [{\"name\": \"symbol\", \"type\": \"entity\", \"description\": \"d\"}]}");
        assertTrue(ws.refused(2).contains("own.json: the kind 'symbol' is already declared by the shipped Extractor "
                + "'symbols'"), ws.refused(2));
        ws.file(".agent-tools/extractors/own.json", "{\"name\": \"own\", \"version\": \"1\", \"kinds\": []}").scan();
        assertEquals(List.of("builtin"), extractors(), "no file for the others");
        var kinds = ws.at("kinds").stdout();
        assertTrue(kinds.contains("\"calls\"") && kinds.contains("symbols@1"), kinds);
    }

    private List<Object> extractors() throws IOException {
        return ((List<?>) ws.manifest().get("extractors")).stream().<Object>map(e -> ((Map<?, ?>) e).get("name"))
                .toList();
    }

    @Test
    void rulesOfAWorkspaceMayUseContainersPartsAndPaths() throws IOException {
        var rules = """
                {"name": "toy", "version": "1", "kinds": [], "nesting": "braces",
                 "parts": {"id": "[a-z]+", "head": "unit (?<name>${id})"},
                 "rules": [
                  {"files": {"glob": ["**/*.toy"]}, "regex": "${head} \\\\{", "container": "${name}",
                   "entity": {"kind": "symbol", "name": "${name}", "attrs": {"container": "${container}"}}},
                  {"files": {"glob": ["**/*.toy"]}, "regex": "do \\\\{", "container": "<do>"},
                  {"files": {"glob": ["**/*.toy"]}, "regex": "^use (?<name>[a-z.]+)$", "relation": {"kind": "imports",
                   "from": "file", "to": {"path": ["${name:path}.toy"], "anywhere": true}}}]}
                """;
        ws.file(".agent-tools/extractors/toy.json", rules)
                .file("legacy/x/a.toy", "use b\nuse d.e\nunit a { do { unit b { } } do { unit b { } } }\n")
                .file("legacy/y/b.toy", "").file("legacy/y/d/e.toy", "");
        ws.scan();
        assertEquals(List.of("legacy/x/a.toy#a", "legacy/x/a.toy#a.<do#2>.b", "legacy/x/a.toy#a.<do>.b"),
                ws.ids("symbol"), "without a key the containers are part of the id");
        assertEquals(List.of("1 file:legacy/y/b.toy", "2 file:legacy/y/d/e.toy"), imports("legacy/x/a.toy"));

        refused(rules.replace("\"nesting\": \"braces\",", ""), "rule 1: '${container}' names no group");
        refused(rules.replace("\"nesting\": \"braces\",", "").replace("\"${container}\"", "\"x\""),
                "container needs the nesting");
        refused(rules.replace("${id}", "${ids}"), "part 'head': '${ids}' names none of the parts [id]");
        refused(rules.replace("\"braces\"", "\"tabs\""), "declaration.nesting must be one of [braces, indentation]");
        refused(rules.replace("${name:path}.toy", "${named}/"), "rule 3: '${named}' names no group");
    }

    private void refused(String declaration, String message) throws IOException {
        ws.file(".agent-tools/extractors/toy.json", declaration);
        var detail = ws.refused(2);
        assertTrue(detail.contains(message), detail);
        assertFalse(detail.contains("null"), detail);
    }
}
