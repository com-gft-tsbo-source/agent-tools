package com.gft.tsbo.agenttools.common.domain.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.template.TemplateException.Phase;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Conformance with Go's {@code text/template}, case by case from its documentation and {@code exec_test.go} /
 * {@code parse_test.go}. Expected output, or {@code PARSE:}/{@code EXEC:} plus a fragment of the error message.
 */
class TemplatesConformanceTest {

    record Case(String name, String template, String expected) {
        @Override
        public String toString() {
            return name;
        }
    }

    private static Case c(String name, String template, String expected) {
        return new Case(name, template, expected);
    }

    static Map<String, Object> data() {
        var map = new LinkedHashMap<String, Object>();
        map.put("two", 2L);
        map.put("one", 1L);
        map.put("three", 3L);
        var data = new LinkedHashMap<String, Object>();
        data.put("str", "foo");
        data.put("int", 17L);
        data.put("float", 1.5);
        data.put("true", true);
        data.put("false", false);
        data.put("empty", "");
        data.put("nil", null);
        data.put("zero", 0L);
        data.put("list", List.of(1L, 2L, 3L));
        data.put("strs", List.of("a", "b", "c"));
        data.put("emptyList", List.of());
        data.put("map", map);
        data.put("emptyMap", Map.of());
        data.put("nested", Map.of("inner", Map.of("name", "deep")));
        data.put("listOfMaps", List.of(Map.of("name", "x"), Map.of("name", "y")));
        data.put("integer", 5);
        return data;
    }

    static Stream<Case> cases() {
        var cases = new ArrayList<Case>();
        // text and fields
        cases.add(c("empty", "", ""));
        cases.add(c("text", "some text", "some text"));
        cases.add(c("field", "-{{.str}}-", "-foo-"));
        cases.add(c("nested field", "{{.nested.inner.name}}", "deep"));
        cases.add(c("missing key", "{{.nope}}",
                "EXEC:template: t:1:2: executing \"t\" at <.nope>: map has no entry for key \"nope\""));
        cases.add(c("field of string", "{{.str.x}}", "EXEC:can't evaluate field x in type string"));
        cases.add(c("field of nil", "{{.nil.x}}", "EXEC:nil pointer evaluating interface {}.x"));
        cases.add(c("field with args", "{{.str 1}}", "EXEC:str is not a method but has arguments"));
        cases.add(c("nil action", "{{nil}}", "EXEC:nil is not a command"));
        cases.add(c("int", "{{.int}}", "17"));
        cases.add(c("java integer", "{{.integer}} {{eq .integer 5}}", "5 true"));
        cases.add(c("float", "{{.float}}", "1.5"));
        cases.add(c("bool", "{{.true}}", "true"));
        cases.add(c("nil value", "{{.nil}}", "<no value>"));
        cases.add(c("list", "{{.list}}", "[1 2 3]"));
        cases.add(c("map sorted", "{{.map}}", "map[one:1 three:3 two:2]"));
        cases.add(c("empty list", "{{.emptyList}}", "[]"));
        cases.add(c("empty map", "{{.emptyMap}}", "map[]"));
        // constants
        cases.add(c("int constant", "{{1}}", "1"));
        cases.add(c("negative", "{{-1}}", "-1"));
        cases.add(c("plus", "{{+7}}", "7"));
        cases.add(c("float constant", "{{1.5}}", "1.5"));
        cases.add(c("exponent", "{{1e3}}", "1000"));
        cases.add(c("hex", "{{0x1F}}", "31"));
        cases.add(c("octal 0o", "{{0o17}}", "15"));
        cases.add(c("octal leading zero", "{{017}}", "15"));
        cases.add(c("binary", "{{0b101}}", "5"));
        cases.add(c("underscores", "{{1_000}}", "1000"));
        cases.add(c("char", "{{'a'}}", "97"));
        cases.add(c("char escape", "{{'\\n'}}", "10"));
        cases.add(c("float with integral value", "{{1.0}}", "1"));
        cases.add(c("large float", "{{1e6}}", "1e+06"));
        cases.add(c("float below exponent", "{{100000.0}}", "100000"));
        cases.add(c("small float", "{{0.0001}}", "0.0001"));
        cases.add(c("tiny float", "{{0.00001}}", "1e-05"));
        cases.add(c("hex float", "{{0x1p-2}}", "0.25"));
        cases.add(c("raw string", "{{`a\\nb`}}", "a\\nb"));
        cases.add(c("string escapes", "{{\"a\\tb\\u00e4\\x41\"}}", "a\tbäA"));
        cases.add(c("unicode", "{{\"ä€😀\"}}", "ä€😀"));
        cases.add(c("bool constant", "{{true}} {{false}}", "true false"));
        cases.add(c("int overflow", "{{99999999999999999999}}", "PARSE:overflows int"));
        cases.add(c("complex", "{{3i}}", "PARSE:complex number constants are not supported"));
        cases.add(c("argument to constant", "{{1 2}}", "EXEC:can't give argument to non-function 1"));
        cases.add(c("bad number", "{{3k}}", "PARSE:bad number syntax"));
        // variables
        cases.add(c("declare", "{{$x := 1}}{{$x}}", "1"));
        cases.add(c("assign", "{{$x := 1}}{{$x = 2}}{{$x}}", "2"));
        cases.add(c("dollar", "{{$.str}}", "foo"));
        cases.add(c("dollar inside with", "{{with .nested}}{{$.str}}{{end}}", "foo"));
        cases.add(c("undefined variable", "{{$x}}", "PARSE:undefined variable \"$x\""));
        cases.add(c("variable scoped to if", "{{if true}}{{$x := 1}}{{end}}{{$x}}",
                "PARSE:undefined variable \"$x\""));
        cases.add(c("assign to outer variable", "{{$x := 1}}{{if true}}{{$x = 2}}{{end}}{{$x}}", "2"));
        cases.add(c("variable fields", "{{$x := .nested}}{{$x.inner.name}}", "deep"));
        cases.add(c("variable with args", "{{$x := 1}}{{$x 2}}", "EXEC:can't give argument to non-function $x"));
        cases.add(c("declaration prints nothing", "{{$x := 7}}", ""));
        cases.add(c("too many declarations", "{{$a, $b := 1}}", "PARSE:too many declarations in command"));
        // if
        cases.add(c("if true", "{{if true}}T{{end}}", "T"));
        cases.add(c("if else", "{{if false}}T{{else}}F{{end}}", "F"));
        cases.add(c("empty string is false", "{{if .empty}}T{{else}}F{{end}}", "F"));
        cases.add(c("empty list is false", "{{if .emptyList}}T{{else}}F{{end}}", "F"));
        cases.add(c("zero is false", "{{if .zero}}T{{else}}F{{end}}", "F"));
        cases.add(c("nil is false", "{{if .nil}}T{{else}}F{{end}}", "F"));
        cases.add(c("map is true", "{{if .map}}T{{end}}", "T"));
        cases.add(c("else if", "{{if false}}a{{else if true}}b{{else}}c{{end}}", "b"));
        cases.add(c("else if chain", "{{if false}}a{{else if false}}b{{else if 1}}c{{end}}", "c"));
        cases.add(c("double else", "{{if 1}}{{else}}{{else}}{{end}}", "PARSE:expected end; found {{else}}"));
        cases.add(c("missing if value", "{{if}}{{end}}", "PARSE:template: t:1: missing value for if"));
        // with
        cases.add(c("with", "{{with .str}}{{.}}{{end}}", "foo"));
        cases.add(c("with else", "{{with .empty}}x{{else}}e{{end}}", "e"));
        cases.add(c("with variable", "{{with $x := .int}}{{$x}}{{.}}{{end}}", "1717"));
        cases.add(c("else with", "{{with .empty}}a{{else with .str}}{{.}}{{end}}", "foo"));
        // range
        cases.add(c("range list", "{{range .list}}<{{.}}>{{end}}", "<1><2><3>"));
        cases.add(c("range index and element", "{{range $i, $e := .strs}}{{$i}}={{$e}} {{end}}", "0=a 1=b 2=c "));
        cases.add(c("range element", "{{range $e := .strs}}{{$e}}{{end}}", "abc"));
        cases.add(c("range else", "{{range .emptyList}}x{{else}}empty{{end}}", "empty"));
        cases.add(c("range map sorted", "{{range $k, $v := .map}}{{$k}}={{$v}};{{end}}", "one=1;three=3;two=2;"));
        cases.add(c("range int", "{{range 3}}{{.}}{{end}}", "012"));
        cases.add(c("range int two variables", "{{range $i, $e := 3}}{{end}}",
                "EXEC:can't use 3 to iterate over more than one variable"));
        cases.add(c("range string", "{{range .str}}{{end}}", "EXEC:range can't iterate over foo"));
        cases.add(c("range nil", "{{range .nil}}x{{else}}none{{end}}", "none"));
        cases.add(c("break", "{{range .list}}{{if eq . 2}}{{break}}{{end}}{{.}}{{end}}", "1"));
        cases.add(c("continue", "{{range .list}}{{if eq . 2}}{{continue}}{{end}}{{.}}{{end}}", "13"));
        cases.add(c("break outside range", "{{break}}", "PARSE:{{break}} outside {{range}}"));
        cases.add(c("inner break", "{{range .list}}{{range $.strs}}{{break}}{{end}}{{.}}{{end}}", "123"));
        cases.add(c("range assign", "{{$e := 0}}{{range $e = .list}}{{end}}{{$e}}", "3"));
        cases.add(c("range over maps", "{{range .listOfMaps}}{{.name}}{{end}}", "xy"));
        // templates
        cases.add(c("define and call", "{{define \"x\"}}X{{.}}{{end}}{{template \"x\" .str}}", "Xfoo"));
        cases.add(c("call without data", "{{define \"x\"}}{{.}}{{end}}{{template \"x\"}}", "<no value>"));
        cases.add(c("undefined template", "{{template \"x\"}}", "EXEC:template \"x\" not defined"));
        cases.add(c("block", "{{block \"b\" .str}}[{{.}}]{{end}}", "[foo]"));
        cases.add(c("multiple definition", "{{define \"a\"}}1{{end}}{{define \"a\"}}2{{end}}",
                "PARSE:multiple definition of template \"a\""));
        cases.add(c("no dynamic scoping", "{{$x := 1}}{{define \"u\"}}{{$x}}{{end}}",
                "PARSE:undefined variable \"$x\""));
        cases.add(c("recursion limit", "{{define \"r\"}}{{template \"r\"}}{{end}}{{template \"r\"}}",
                "EXEC:exceeded maximum template depth (256)"));
        cases.add(c("dollar in called template", "{{define \"u\"}}{{$}}{{end}}{{template \"u\" .str}}", "foo"));
        cases.add(c("redefining the parsed template", "{{define \"t\"}}x{{end}}y",
                "PARSE:multiple definition of template \"t\""));
        cases.add(c("undefined function in definition", "{{define \"c\"}}{{sub1 .}}{{end}}",
                "PARSE:function \"sub1\" not defined"));
        // trim markers and comments
        cases.add(c("trim both", "a  {{- 1 -}}  b", "a1b"));
        cases.add(c("trim newline", "a \n{{- 3}}", "a3"));
        cases.add(c("trim right", "{{3 -}}\n b", "3b"));
        cases.add(c("minus is not trim", "{{-3}}", "-3"));
        cases.add(c("comment", "a {{/* comment */}} b", "a  b"));
        cases.add(c("comment trimmed", "a {{- /* comment */ -}} b", "ab"));
        cases.add(c("comment without spaces", "x{{/*c*/}}y", "xy"));
        cases.add(c("unclosed comment", "{{/* c", "PARSE:unclosed comment"));
        cases.add(c("comment before action", "{{/* c */ 3}}", "PARSE:comment ends before closing delimiter"));
        cases.add(c("newline in action", "{{if\ntrue}}x{{end}}", "x"));
        // pipelines
        cases.add(c("pipeline final argument", "{{\"x\" | printf \"%s-%s\" \"a\"}}", "a-x"));
        cases.add(c("pipeline quote", "{{.str | printf \"%q\"}}", "\"foo\""));
        cases.add(c("non executable stage", "{{1 | 2}}", "PARSE:non executable command in pipeline stage 2"));
        cases.add(c("parenthesized chain", "{{(index .listOfMaps 1).name}}", "y"));
        cases.add(c("parenthesized argument", "{{printf \"%d\" (len .list)}}", "3"));
        cases.add(c("field after literal", "{{\"x\".y}}", "PARSE:unexpected . after term"));
        cases.add(c("field after nil", "{{nil.x}}", "PARSE:unexpected . after term \"nil\""));
        cases.add(c("undefined function", "{{nope}}", "PARSE:function \"nope\" not defined"));
        cases.add(c("function as argument", "{{len list}}", "0"));
        cases.add(c("unexpected end", "{{end}}", "PARSE:template: t:1: unexpected {{end}}"));
        cases.add(c("unexpected EOF", "{{if true}}", "PARSE:unexpected EOF"));
        cases.add(c("unclosed paren", "{{(1}}", "PARSE:unclosed left paren"));
        cases.add(c("unexpected paren", "{{1)}}", "PARSE:unexpected \")\" in command"));
        cases.add(c("unterminated string", "{{\"x}}", "PARSE:unterminated quoted string"));
        cases.add(c("unclosed action", "{{", "PARSE:unclosed action"));
        cases.add(c("unexpected character", "{{%}}", "PARSE:unexpected \"%\" in command"));
        cases.add(c("parse error line", "a\nb\n{{end}}", "PARSE:template: t:3: unexpected {{end}}"));
        cases.add(c("exec error position", "a\n  {{.nope}}", "EXEC:template: t:2:4: executing \"t\" at <.nope>"));
        // builtins: and, or, not
        cases.add(c("and returns first false", "{{and 1 0 \"x\"}}", "0"));
        cases.add(c("and returns last", "{{and 1 2}}", "2"));
        cases.add(c("or returns first true", "{{or 0 \"\" \"x\"}}", "x"));
        cases.add(c("or returns last", "{{or 0 \"\"}}", ""));
        cases.add(c("or short-circuits", "{{or true .nope}}", "true"));
        cases.add(c("and short-circuits", "{{and false .nope}}", "false"));
        cases.add(c("and pipeline", "{{1 | and true}}", "1"));
        cases.add(c("and without args", "{{and}}", "EXEC:wrong number of args for and: want at least 1 got 0"));
        cases.add(c("not", "{{not 0}} {{not .str}}", "true false"));
        // len, index, slice
        cases.add(c("len list", "{{len .list}}", "3"));
        cases.add(c("len bytes", "{{len \"äb\"}}", "3"));
        cases.add(c("len map", "{{len .map}}", "3"));
        cases.add(c("len int", "{{len 3}}", "EXEC:error calling len: len of type int"));
        cases.add(c("len arity", "{{len}}", "EXEC:wrong number of args for len: want 1 got 0"));
        cases.add(c("index list", "{{index .list 1}}", "2"));
        cases.add(c("index map", "{{index .map \"two\"}}", "2"));
        cases.add(c("index missing key", "{{index .map \"nope\"}}", "<no value>"));
        cases.add(c("index out of range", "{{index .list 5}}", "EXEC:error calling index: index out of range: 5"));
        cases.add(c("index nested", "{{index .listOfMaps 0 \"name\"}}", "x"));
        cases.add(c("index string", "{{index \"abc\" 1}}", "98"));
        cases.add(c("index nil", "{{index .nil 1}}", "EXEC:index of untyped nil"));
        cases.add(c("index with string", "{{index .list \"x\"}}", "EXEC:cannot index slice/array with type string"));
        cases.add(c("index no indexes", "{{index .str}}", "foo"));
        cases.add(c("slice from", "{{slice .list 1}}", "[2 3]"));
        cases.add(c("slice range", "{{slice .list 1 2}}", "[2]"));
        cases.add(c("slice string", "{{slice \"abcd\" 1 3}}", "bc"));
        cases.add(c("slice inverted", "{{slice .list 2 1}}", "EXEC:invalid slice index: 2 > 1"));
        cases.add(c("slice 3-index string", "{{slice \"abc\" 0 1 2}}", "EXEC:cannot 3-index slice a string"));
        // comparison
        cases.add(c("eq", "{{eq 1 1}} {{eq 1 2}}", "true false"));
        cases.add(c("eq many", "{{eq 1 2 1}}", "true"));
        cases.add(c("eq strings", "{{eq .str \"foo\"}}", "true"));
        cases.add(c("eq incompatible", "{{eq 1 \"a\"}}", "EXEC:incompatible types for comparison"));
        cases.add(c("eq nil", "{{eq .nil nil}} {{eq .str nil}}", "true false"));
        cases.add(c("eq non-comparable", "{{eq .list .list}}", "EXEC:non-comparable type"));
        cases.add(c("eq missing argument", "{{eq 1}}", "EXEC:missing argument for comparison"));
        cases.add(c("ne", "{{ne 1 2}}", "true"));
        cases.add(c("lt", "{{lt 1 2}} {{lt \"a\" \"b\"}} {{lt 1.5 2.5}}", "true true true"));
        cases.add(c("lt incompatible", "{{lt 1 1.5}}", "EXEC:incompatible types for comparison"));
        cases.add(c("lt bool", "{{lt true false}}", "EXEC:invalid type for comparison"));
        cases.add(c("le gt ge", "{{le 2 2}} {{gt 3 2}} {{ge 2 3}}", "true true false"));
        // print, println, printf
        cases.add(c("print spaces", "{{print 1 2}}", "1 2"));
        cases.add(c("print strings", "{{print \"a\" \"b\"}}", "ab"));
        cases.add(c("print mixed", "{{print \"a\" 1}}", "a1"));
        cases.add(c("print nil", "{{print nil}}", "<nil>"));
        cases.add(c("println", "{{println 1 \"a\"}}", "1 a\n"));
        cases.add(c("printf verbs", "{{printf \"%5.2f|%-4d|%03d|%x|%q|%v|%t\" 3.14159 7 7 255 \"hi\" .list true}}",
                " 3.14|7   |007|ff|\"hi\"|[1 2 3]|true"));
        cases.add(c("printf %e", "{{printf \"%e\" 1234.5678}}", "1.234568e+03"));
        cases.add(c("printf %g", "{{printf \"%g\" 0.000012345}}", "1.2345e-05"));
        cases.add(c("printf %.3g", "{{printf \"%.3g\" 1234.0}}", "1.23e+03"));
        cases.add(c("printf %g integral", "{{printf \"%g\" 100.0}}", "100"));
        cases.add(c("printf missing", "{{printf \"%d %s\"}}", "%!d(MISSING) %!s(MISSING)"));
        cases.add(c("printf bad verb", "{{printf \"%d\" \"x\"}}", "%!d(string=x)"));
        cases.add(c("printf extra", "{{printf \"%s\" 1 2}}", "%!s(int=1)%!(EXTRA int=2)"));
        cases.add(c("printf half even on binary", "{{printf \"%.2f\" 2.675}}", "2.67"));
        cases.add(c("printf char and unicode", "{{printf \"%c|%U\" 65 65}}", "A|U+0041"));
        cases.add(c("printf zero padded float", "{{printf \"%08.3f\" -3.5}}", "-003.500"));
        cases.add(c("printf plus", "{{printf \"%+d\" 5}}", "+5"));
        cases.add(c("printf sharp hex", "{{printf \"%#x\" 255}}", "0xff"));
        cases.add(c("printf hex string", "{{printf \"%x\" \"hi\"}}", "6869"));
        cases.add(c("printf string precision", "{{printf \"%6.2s|\" \"abc\"}}", "    ab|"));
        cases.add(c("printf map", "{{printf \"%v\" .map}}", "map[one:1 three:3 two:2]"));
        cases.add(c("printf go syntax", "{{printf \"%#v\" .strs}}", "[]interface {}{\"a\", \"b\", \"c\"}"));
        cases.add(c("printf percent", "{{printf \"100%%\"}}", "100%"));
        cases.add(c("printf star width", "{{printf \"%*d|\" 4 7}}", "   7|"));
        cases.add(c("printf list elementwise", "{{printf \"%q\" .strs}}", "[\"a\" \"b\" \"c\"]"));
        cases.add(c("printf format type", "{{printf 1}}",
                "EXEC:error calling printf: wrong type for value; expected string; got int"));
        // html, js, urlquery
        cases.add(c("html", "{{html \"<a href='x'>&\\\"</a>\"}}", "&lt;a href=&#39;x&#39;&gt;&amp;&#34;&lt;/a&gt;"));
        cases.add(c("js", "{{js \"a'b\\\"<>&=\\\\\"}}", "a\\'b\\\"\\u003C\\u003E\\u0026\\u003D\\\\"));
        cases.add(c("urlquery", "{{urlquery \"a b&c=ä\"}}", "a+b%26c%3D%C3%A4"));
        cases.add(c("html of several", "{{html 1 2}}", "1 2"));
        // helpers
        cases.add(c("hasPrefix", "{{hasPrefix \"at-\" \"at-task\"}}", "true"));
        cases.add(c("hasPrefix pipeline", "{{\"at-task\" | hasPrefix \"at-\"}}", "true"));
        cases.add(c("hasSuffix", "{{\"x.md\" | hasSuffix \".md\"}}", "true"));
        cases.add(c("contains", "{{\"abc\" | contains \"b\"}}", "true"));
        cases.add(c("lower upper", "{{lower \"AbC\"}}{{upper \"AbC\"}}", "abcABC"));
        cases.add(c("trim", "[{{trim \"  a b \\n\"}}]", "[a b]"));
        cases.add(c("trimPrefix trimSuffix", "{{trimPrefix \"at-\" \"at-task\"}} {{trimSuffix \".md\" \"a.md\"}}",
                "task a"));
        cases.add(c("replace", "{{replace \"a\" \"b\" \"aaa\"}}", "bbb"));
        cases.add(c("join", "{{.strs | join \", \"}}", "a, b, c"));
        cases.add(c("join numbers", "{{join \"+\" .list}}", "1+2+3"));
        cases.add(c("split", "{{split \",\" \"a,b\"}} {{index (split \",\" \"a,b\") 1}}", "[a b] b"));
        cases.add(c("split empty separator", "{{split \"\" \"ab\"}}", "[a b]"));
        cases.add(c("default missing", "{{index .map \"nope\" | default \"d\"}}", "d"));
        cases.add(c("default present", "{{.str | default \"d\"}}", "foo"));
        cases.add(c("default empty", "{{\"\" | default \"d\"}}", "d"));
        cases.add(c("list", "{{list 1 \"a\"}}", "[1 a]"));
        cases.add(c("dict", "{{(dict \"a\" 1).a}}", "1"));
        cases.add(c("dict odd", "{{dict \"a\"}}", "EXEC:dict expects an even number of arguments"));
        cases.add(c("template with dict", "{{define \"u\"}}{{.x}}-{{.y}}{{end}}{{template \"u\" (dict \"x\" 1 \"y\" .str)}}",
                "1-foo"));
        cases.add(c("helper type error", "{{hasPrefix 1 \"a\"}}",
                "EXEC:error calling hasPrefix: wrong type for value; expected string; got int"));
        return cases.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void conformsToGo(Case testCase) {
        String expected = testCase.expected();
        if (expected.startsWith("PARSE:") || expected.startsWith("EXEC:")) {
            Phase phase = expected.startsWith("PARSE:") ? Phase.PARSE : Phase.EXECUTE;
            String fragment = expected.substring(expected.indexOf(':') + 1);
            var e = assertThrows(TemplateException.class,
                    () -> Templates.builder().build().parse("t", testCase.template()).execute("t", data()));
            assertEquals(phase, e.phase(), e.getMessage());
            assertTrue(e.getMessage().contains(fragment), () -> "message was: " + e.getMessage());
        } else {
            assertEquals(expected, Templates.builder().build().parse("t", testCase.template()).execute("t", data()));
        }
    }
}
