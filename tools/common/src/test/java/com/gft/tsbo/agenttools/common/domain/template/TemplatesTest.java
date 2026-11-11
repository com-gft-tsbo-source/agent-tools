package com.gft.tsbo.agenttools.common.domain.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.domain.template.TemplateException.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TemplatesTest {

    private static String render(Templates templates, String text, Object data) {
        return templates.parse("t", text).execute("t", data);
    }

    @Nested
    class Delimiters {

        @Test
        void customDelimitersReplaceTheDefaultOnes() {
            var templates = Templates.builder().delims("[[", "]]").build();
            assertEquals("foo {{.x}}", render(templates, "[[.x]] {{.x}}", Map.of("x", "foo")));
        }

        @Test
        void trimMarkersWorkWithCustomDelimiters() {
            var templates = Templates.builder().delims("[[", "]]").build();
            assertEquals("afoob", render(templates, "a [[- .x -]] b", Map.of("x", "foo")));
        }

        @Test
        void literalBracesCanBePrinted() {
            assertEquals("{{x}}", render(Templates.builder().build(), "{{\"{{\"}}x}}", null));
        }
    }

    @Nested
    class RegisteredFunctions {

        @Test
        void registeredFunctionsCanBeCalled() {
            var templates = Templates.builder()
                    .function("double", TemplateFunction.fixed(1, a -> (Long) a.get(0) * 2))
                    .build();
            assertEquals("42", render(templates, "{{double 21}}", null));
        }

        @Test
        void recursionWorksThroughRegisteredFunctions() {
            var templates = Templates.builder()
                    .function("dec", TemplateFunction.fixed(1, a -> (Long) a.get(0) - 1))
                    .build();
            String text = "{{define \"c\"}}{{if gt . 0}}{{.}}{{template \"c\" (dec .)}}{{end}}{{end}}"
                    + "{{template \"c\" 3}}";
            assertEquals("321", render(templates, text, null));
        }

        @Test
        void keywordsAndMalformedNamesAreNoFunctionNames() {
            var builder = Templates.builder();
            var body = TemplateFunction.fixed(0, a -> null);
            assertThrows(IllegalArgumentException.class, () -> builder.function("if", body));
            assertThrows(IllegalArgumentException.class, () -> builder.function("a-b", body));
        }

        @Test
        void aFailingFunctionNamesItself() {
            var templates = Templates.builder()
                    .function("boom", TemplateFunction.fixed(0, a -> {
                        throw new IllegalStateException("no luck");
                    }))
                    .build();
            var e = assertThrows(TemplateException.class, () -> render(templates, "{{boom}}", null));
            assertTrue(e.getMessage().endsWith("error calling boom: no luck"), e.getMessage());
        }
    }

    @Nested
    class TemplateSet {

        @Test
        void theLoaderSuppliesUndefinedTemplatesOnFirstUse() {
            var loaded = new ArrayList<String>();
            var templates = Templates.builder()
                    .loader(name -> {
                        loaded.add(name);
                        return name.equals("_partials/p") ? Optional.of("P{{.x}}") : Optional.empty();
                    })
                    .build();
            String text = "{{template \"_partials/p\" .}}{{template \"_partials/p\" .}}";
            assertEquals("PxPx", render(templates, text, Map.of("x", "x")));
            assertEquals(List.of("_partials/p"), loaded);
        }

        @Test
        void aLaterDefinitionOverridesABlock() {
            var templates = Templates.builder().build()
                    .parse("main", "<{{block \"b\" .}}default{{end}}>")
                    .parse("override", "{{define \"b\"}}over{{end}}");
            assertEquals("<over>", templates.execute("main", null));
        }

        @Test
        void anEmptyDefinitionDoesNotReplaceAFullOne() {
            var templates = Templates.builder().build()
                    .parse("a", "full")
                    .parse("b", "{{define \"a\"}}  {{end}}");
            assertEquals("full", templates.execute("a", null));
        }

        @Test
        void onlyDefinitionsMakeAnEmptyTemplate() {
            var templates = Templates.builder().build().parse("t", "{{define \"x\"}}X{{end}}");
            assertEquals(Set.of("t", "x"), templates.names());
            assertEquals("", templates.execute("t", null));
            assertEquals("X", templates.execute("x", null));
        }

        @Test
        void anUnknownTemplateIsAnExecutionError() {
            var e = assertThrows(TemplateException.class, () -> Templates.builder().build().execute("x", null));
            assertEquals(Phase.EXECUTE, e.phase());
        }
    }
}
