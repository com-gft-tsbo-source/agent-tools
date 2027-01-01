package com.gft.tsbo.agenttools.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The shipped Extractors for JavaScript, TypeScript, C and C++ (Extractors and chunks item 1). */
class ScriptAndCLanguagesCliTest {

    @TempDir
    Path dir;

    private ScanWorkspace ws;

    @BeforeEach
    void setUp() throws IOException {
        ws = new ScanWorkspace(dir);
    }

    /** The symbols of a file as {@code <form> <key>}, in the order of their lines. */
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

    private List<String> imports(String path) throws IOException {
        return ws.relations().stream().filter(r -> r.get("kind").equals("imports")
                && r.get("from").equals("file:" + path)).sorted((a, b) -> Integer.compare(line(a), line(b)))
                .map(r -> line(r) + " " + String.valueOf(r.get("to")).replace("file:legacy/", "")).toList();
    }

    @Test
    void theSymbolsOfJavaScript() throws IOException {
        ws.file("legacy/shop.js", """
                // function comment() {}
                /* class Comment { } */
                const text = "function quoted() {", other = 'class Q {';
                const tpl = `function no() { ${items.map((i) => `{ ${i} `)} class No {`;
                const re = /function re\\(\\) \\{[/{]/g;
                const half = total / 2; const more = half / 3;
                export default class Shop extends mixin(Base, { a: 1 }) {
                  #count = 0;
                  static cache = {};
                  constructor(name, { deep = {} } = {}) {
                    super(name);
                    if (name) { this.go(); } else if (deep) { stop(); }
                    for (const x of deep) { go(x); }
                    switch (name) { case FOO: { break; } }
                  }
                  async load(id) { return fetch(id); }
                  get total() { return 1; }
                  set total(value) { }
                  static *walk(a = "}") { yield a; }
                  #hidden() { }
                  [Symbol.iterator]() { }
                  handle = (e) => { function deep() { } };
                  static #make = async function () { };
                }
                function outer(a, b) {
                  function inner() { }
                  items.forEach(function (x) { function deep() { } });
                  items.map((x) => { function deep() { } });
                  return inner;
                }
                async function* gen() { }
                export const arrow = async (a, b = {}) => { };
                let short = x => x * 2;
                var named = function inside(a) { function in2() { } };
                const Klass = class Inner extends Base { run() { } };
                Shop.prototype.pay = function (sum) { function check() { } };
                exports.helper = function () { };
                module.exports.other = (a) => a;
                function Old() {
                  this.run = function (a) { this.x = 1; };
                  this.parts.stop = () => { };
                }
                App.utils.load = function (a) { function inner() { } };
                App.utils.walk = function* () { };
                window.onload = async () => { };
                App.first = App.second = function () { };
                App.count = 1 + 2; App.other = App.utils.load;
                const api = {
                  load() { },
                  save: function (x) { },
                  list: () => [],
                  nested: { deep: async (a) => { } },
                };
                register({ start() { } });
                (function () { function init() { } })();
                """).file("legacy/a.js", "module.exports = function (a) { function b() { } };\n")
                .file("legacy/b.js", "module.exports = { run() { }, stop: () => { } };\n")
                .file("legacy/c.js", "export default async (a) => { };\n")
                .file("legacy/d.jsx", "export default function () {\n  const f = () => <p title=\"{\">it's {x} </p>;\n"
                        + "  return <A b={() => { go(); }} />;\n}\nexport function B() { }\n");

        var answer = ws.scan();

        assertEquals("""
                class Shop
                method Shop.constructor
                method Shop.load
                getter Shop.total
                generator Shop.walk
                method Shop.#hidden
                method Shop.[Symbol.iterator]
                function Shop.handle
                function Shop.handle.deep
                function Shop.#make
                function outer
                function outer.inner
                function outer.<function>.deep
                function outer.<function#2>.deep
                generator gen
                function arrow
                function short
                function named
                function named.in2
                class Klass
                method Klass.run
                method Shop.pay
                function Shop.pay.check
                function helper
                function other
                function Old
                method Old.run
                method Old.parts.stop
                method App.utils.load
                function App.utils.load.inner
                generator App.utils.walk
                method window.onload
                method App.first
                method api.load
                method api.save
                method api.list
                method api.nested.deep
                method <object>.start
                function <function>.init""", symbols("legacy/shop.js"));
        assertEquals("function exports\nfunction exports.b", symbols("legacy/a.js"));
        assertEquals("method <exports>.run\nmethod <exports>.stop", symbols("legacy/b.js"));
        assertEquals("function default", symbols("legacy/c.js"));
        assertEquals("function default\nfunction default.f\nfunction B", symbols("legacy/d.jsx"));
        assertEquals(Map.of("form", "class", "bases", "extends mixin(Base, { a: 1 })", "modifiers", "export default"),
                ws.attrs("symbol:legacy/shop.js#Shop"));
        assertEquals(Map.of("form", "function", "signature", "(a, b = {})", "modifiers", "async"),
                ws.attrs("symbol:legacy/shop.js#arrow"));
        assertEquals("Shop", ws.attrs("symbol:legacy/shop.js#Shop.pay").get("container"));
        assertEquals("App.utils", ws.attrs("symbol:legacy/shop.js#App.utils.load").get("container"));
        assertEquals("Old", ws.attrs("symbol:legacy/shop.js#Old.run").get("container"));
        assertEquals(List.of(), answer.get("warnings"));
    }

    @Test
    void theSymbolsOfTypeScript() throws IOException {
        ws.file("legacy/shop.ts", """
                @Component({ selector: "x" })
                export abstract class Shop<T extends Base = {}> extends Base<T> implements Runnable, Other<{ a: T }> {
                  constructor(private readonly cb: (x: number) => void) { super(); }
                  find(id: number): Order;
                  find(id: string): Order;
                  find(id: any): Order { return find(id); }
                  @Input() set name(value: string) { }
                  protected abstract area(): number;
                  private handler: (e: Event) => void;
                  @Bound() private readonly change: Handler<Event> = (e: Event): void => { };
                  async load<K>(a: { b: string }, ...rest: K[]): Promise<Map<string, K[]>> { }
                  guard(x: unknown): x is { a: string } { return true; }
                }
                interface Shape { area(): number; readonly name: string; on: (a: string) => void; }
                export interface Wide extends Shape {
                  width(a?: number): { x: number };
                }
                type Pair<A, B> = [A, B];
                export type Handler = (e: Event) => void;
                const enum Color { Red }
                declare enum Size { Big }
                namespace Geo.Inner { export function dist(a: number): number { return a; } }
                function over(a: string): void;
                function over(a: number): void;
                function over(a: any): void { }
                declare function bare(x: string): void
                abstract class Visitor {
                  abstract visit(node: Node);
                  if(cond: boolean): Visitor {
                  }
                }
                declare function ambient(x: string): () => void;
                export const typed: (a: string) => number = (a: string): number => { return 1; };
                const generic = <T,>(a: T): T => a;
                const table: Record<string, Fn> = {
                  one: (a: number) => { },
                  two: (a: number) => a + 1,
                };
                """);

        var answer = ws.scan();

        assertEquals("""
                class Shop
                method Shop.constructor(private readonly cb: (x: number) => void)
                method Shop.find(id: number)
                method Shop.find(id: string)
                method Shop.find(id: any)
                setter Shop.name(value: string)
                method Shop.area()
                function Shop.change(e: Event)
                method Shop.load(a: { b: string }, ...rest: K[])
                method Shop.guard(x: unknown)
                interface Shape
                interface Wide
                method Wide.width(a?: number)
                type Pair
                type Handler
                enum Color
                enum Size
                namespace Geo.Inner
                function Geo.Inner.dist(a: number)
                function over(a: string)
                function over(a: number)
                function over(a: any)
                function bare(x: string)
                class Visitor
                method Visitor.visit(node: Node)
                method Visitor.if(cond: boolean)
                function ambient(x: string)
                function typed(a: string)
                function generic(a: T)
                method table.one(a: number)
                method table.two(a: number)""", symbols("legacy/shop.ts"));
        assertEquals(Map.of("form", "class", "annotations", "@Component({ selector: \"x\" })", "modifiers",
                "export abstract", "type-parameters", "<T extends Base = {}>", "bases",
                "extends Base<T> implements Runnable, Other<{ a: T }>"), ws.attrs("symbol:legacy/shop.ts#Shop"));
        assertEquals("(a: { b: string }, ...rest: K[]): Promise<Map<string, K[]>>", ws.attrs(
                "symbol:legacy/shop.ts#Shop.load(a: { b: string }, ...rest: K[])").get("signature"));
        assertEquals(List.of(), answer.get("warnings"));
    }

    @Test
    void theImportsOfJavaScriptAndTypeScript() throws IOException {
        ws.file("legacy/app/main.ts", """
                import { a,
                  b } from './a';
                import type { T } from "../types";
                import './style.css';
                export * from './lib';
                export { x } from './lib/x.js';
                const y = require('./old');
                const z = await import(/* chunk */ './lazy');
                import React from 'react';
                import p from '@/a';
                // import './comment';
                const text = "import './a'";
                import up from '..';
                import gone from './gone';
                """).file("legacy/app/a.ts", "").file("legacy/types.d.ts", "").file("legacy/app/style.css", "")
                .file("legacy/app/lib/index.ts", "").file("legacy/app/lib/x.ts", "").file("legacy/app/old.js", "")
                .file("legacy/app/lazy.tsx", "").file("legacy/index.js", "").file("legacy/react.js", "");

        var answer = ws.scan();

        assertEquals(List.of("1 app/a.ts", "3 types.d.ts", "4 app/style.css", "5 app/lib/index.ts", "6 app/lib/x.ts",
                "7 app/old.js", "8 app/lazy.tsx", "13 index.js"), imports("legacy/app/main.ts"));
        assertEquals(Map.of("imports", Map.of("unresolved", 1L, "ambiguous", 0L)), answer.get("relations-left-out"));
    }

    @Test
    void theSymbolsOfC() throws IOException {
        ws.file("legacy/order.c", """
                /* int comment(void) { } */
                #include <stdio.h>
                #define MAX(a, b) ((a) > (b) ? (a) : (b))
                #define BEGIN if (1) { \\
                    int hidden(void) {
                #define PLAIN 1
                static const char *text = "int quoted(void) {";
                char brace = '{';
                int prototype(int a);
                extern int other(void);

                struct order {
                    int id;
                    struct { int x; } point;
                    int (*cmp)(const void *, const void *);
                };
                typedef struct { int a; union { int b; } u; } Anon;
                typedef struct node { struct node *next; } Node, *NodePtr;
                typedef enum { RED, GREEN } Color;
                enum size { BIG };
                union any { int i; };
                typedef unsigned long ulong_t;
                typedef int (*compare_fn)(const void *, const void *);
                struct order table[] = { { 1 }, { 2 } };

                static inline struct order *find_order(const char *name, int (*cb)(int))
                {
                    if (name) { return 0; } else if (cb) { }
                    for (;;) { }
                    while (cb(1)) { }
                    switch (*name) { default: { } }
                    return table;
                }

                int
                main (int argc, char **argv)
                {
                }

                old_style(a, b)
                    int a;
                    char *b;
                {
                    return a;
                }

                long older(a)
                    long a;
                { return a; }
                unsigned long long wide(void) { }
                """);

        var answer = ws.scan();

        assertEquals("""
                macro MAX
                struct order
                struct Anon
                typedef Node
                struct node
                enum Color
                enum size
                union any
                typedef ulong_t
                typedef compare_fn
                function find_order
                function main
                function old_style
                function older
                function wide""", symbols("legacy/order.c"));
        assertEquals(Map.of("form", "function", "signature", "(const char *name, int (*cb)(int))", "modifiers",
                "static inline"), ws.attrs("symbol:legacy/order.c#find_order"));
        assertEquals(List.of(), answer.get("warnings"));
    }

    private static final String CPP = """
            #pragma once
            namespace shop::core {
            class Order;
            template <typename T, int N = (3 > 2)>
            class Stack : public Base<T>, private Other {
            public:
                explicit Stack(int n) : Base<T>(n), items_{n} { }
                Stack(const Stack&) = delete;
                ~Stack() { }
                void push(const T& v) { helper([&](int x) { struct Local { }; }); }
                T top() const { return T(); }
                T& top() { return t; }
                int declared(int a);
                Stack& operator=(const Stack& o) { return *this; }
                bool operator()(int a) const noexcept { return true; }
                operator bool() const { return true; }
            private:
                enum class State : int { On, Off };
                struct Node { int v; };
            };
            template <> class Stack<int> { Stack() { } };
            template <class T> T max_of(T a, T b) { return a; }
            template <> int max_of<int>(int a, int b) { return a; }
            template <class T> constexpr T pi = T(3.14);
            template <class T> bool operator<(const Vec<T>& a, const Vec<T>& b) { return true; }
            template <class T> bool operator>=(const Vec<T>& a, const Vec<T>& b) API_NOEXCEPT { return true; }
            template <class T> using Vec = std::vector<T>;
            using Id = unsigned int;
            template <class T> concept Small = sizeof(T) < 4;
            }
            """;

    @Test
    void theSymbolsOfCpp() throws IOException {
        ws.file("legacy/stack.hpp", CPP).file("legacy/order.cpp", """
                #include "stack.hpp"
                namespace { int helper(int a) { return a; } }
                const char *raw = R"x(class No { void no() { )" )x";
                shop::Order::Order(int a) : a_(a), b_{a} { }
                shop::Order::~Order() { }
                void shop::Order::cancel(const std::string& why) const { }
                std::vector<int> Order::ids() const noexcept { return {}; }
                bool Order::operator==(const Order& o) const { return true; }
                Order::operator bool() const { return true; }
                template <class T> void Stack<T>::push(const T& v) { }
                template <class T> Stack<T>::Stack(int n) { }
                struct Order::Impl { int a; };
                auto trailing(int a) -> std::map<int, int> { return {}; }
                extern "C" { void c_name(void) { } }
                [[nodiscard]] static int marked() { return 1; }
                int main() {
                    auto f = [](int a) -> int { return a; };
                    if (Order o{1}; o) { }
                    std::vector<int> v{1, 2};
                    try { } catch (const std::exception& e) { }
                }
                """);

        var answer = ws.scan();

        assertEquals("""
                namespace shop.core
                class shop.core.Stack
                constructor shop.core.Stack.Stack(int n)
                destructor shop.core.Stack.~Stack()
                function shop.core.Stack.push(const T& v)
                struct shop.core.Stack.push(const T& v).<function>.Local
                function shop.core.Stack.top() const
                function shop.core.Stack.top()
                function shop.core.Stack.operator=(const Stack& o)
                function shop.core.Stack.operator()(int a) const
                function shop.core.Stack.operator bool() const
                enum class shop.core.Stack.State
                struct shop.core.Stack.Node
                class shop.core.Stack<int>
                constructor shop.core.Stack<int>.Stack()
                function shop.core.max_of(T a, T b)
                function shop.core.max_of<int>(int a, int b)
                variable shop.core.pi
                function shop.core.operator<(const Vec<T>& a, const Vec<T>& b)
                function shop.core.operator>=(const Vec<T>& a, const Vec<T>& b)
                using shop.core.Vec
                using shop.core.Id
                concept shop.core.Small""", symbols("legacy/stack.hpp"));
        assertEquals("""
                function <namespace>.helper(int a)
                constructor shop.Order.Order(int a)
                destructor shop.Order.~Order()
                function shop.Order.cancel(const std::string& why) const
                function Order.ids() const
                function Order.operator==(const Order& o) const
                function Order.operator bool() const
                function Stack.push(const T& v)
                constructor Stack.Stack(int n)
                struct Order.Impl
                function trailing(int a)
                function c_name(void)
                function marked()
                function main()""", symbols("legacy/order.cpp"));
        assertEquals(Map.of("form", "class", "container", "shop.core", "type-parameters",
                "<typename T, int N = (3 > 2)>", "bases", ": public Base<T>, private Other"),
                ws.attrs("symbol:legacy/stack.hpp#shop.core.Stack"));
        assertEquals("shop.Order", ws.attrs("symbol:legacy/order.cpp#shop.Order.cancel(const std::string& why) const")
                .get("container"));
        assertEquals(List.of(), answer.get("warnings"));
    }

    @Test
    void aHeaderCountsAsCAndIsReadForCppToo() throws IOException {
        ws.file("legacy/stack.h", "class Stack {\n  Stack(int a) { }\n  int get(int a) { }\n  int get(long a) { }\n"
                + "  ~Stack() { }\n};\nnamespace n { template <class T> struct S { }; }\nvoid Stack::go(int a) { }\n")
                .scan();
        assertEquals("class Stack\nconstructor Stack.Stack\nfunction Stack.get\ndestructor Stack.~Stack\n"
                + "namespace n\nstruct n.S\nfunction Stack.go", symbols("legacy/stack.h"));

        ws.config("facts: {languages: {'.h': 'C++'}}\n").scan();
        assertEquals("class Stack\nconstructor Stack.Stack(int a)\nfunction Stack.get(int a)\nfunction Stack.get(long a)\n"
                + "destructor Stack.~Stack()\nnamespace n\nstruct n.S\nfunction Stack.go(int a)",
                symbols("legacy/stack.h"));
    }

    @Test
    void anIfdefMayLeaveTheBracesUnbalanced() throws IOException {
        ws.file("legacy/a.c", """
                int first(int a)
                {
                #ifdef A
                    if (a) {
                #else
                    if (!a) {
                #endif
                    }
                }
                struct s {
                    int a;
                };
                int second(int a)
                {
                }
                """).scan();
        assertEquals("function first\nstruct s\nfunction second", symbols("legacy/a.c"));
    }

    @Test
    void theIncludes() throws IOException {
        ws.file("legacy/src/net/a.c", """
                #include "b.h"
                #include "far.h"
                #include "net/c.h"
                #  include <shop/api.h>
                #include <string.h>
                #include <sys/types.h>
                /* #include "b.h" */
                #include "../up.h"
                #include "twice.h"
                """).file("legacy/src/net/b.h", "").file("legacy/include/far.h", "").file("legacy/src/net/c.h", "")
                .file("legacy/include/shop/api.h", "").file("legacy/lib/string.h", "").file("legacy/src/up.h", "")
                .file("legacy/x/twice.h", "").file("legacy/y/twice.h", "");

        var answer = ws.scan();

        assertEquals(List.of("1 src/net/b.h", "2 include/far.h", "3 src/net/c.h", "4 include/shop/api.h",
                "8 src/up.h"), imports("legacy/src/net/a.c"));
        assertEquals(Map.of("imports", Map.of("unresolved", 1L, "ambiguous", 1L)), answer.get("relations-left-out"));
    }
}
