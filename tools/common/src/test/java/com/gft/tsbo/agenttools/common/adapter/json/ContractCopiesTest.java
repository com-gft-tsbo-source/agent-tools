package com.gft.tsbo.agenttools.common.adapter.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gft.tsbo.agenttools.common.adapter.system.NioTextFiles;
import com.gft.tsbo.agenttools.common.adapter.yaml.SnakeYamlCodec;
import com.gft.tsbo.agenttools.common.domain.contract.InvalidContractException;
import com.gft.tsbo.agenttools.common.port.YamlCodec;
import com.gft.tsbo.agenttools.common.usecase.Contracts;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ContractCopiesTest {

    private static final String TEXT = "a: 1\nb: [1.5, true, null, 'arrow →']\nc: |\n  two\n  lines\n";

    @TempDir
    Path dir;

    private final AtomicInteger parsed = new AtomicInteger();
    private final YamlCodec yaml = new YamlCodec() {
        private final YamlCodec real = new SnakeYamlCodec();

        @Override
        public Object parse(String text) {
            parsed.incrementAndGet();
            return real.parse(text);
        }

        @Override
        public String write(Object tree) {
            return real.write(tree);
        }
    };

    private ContractCopies copies() {
        return new ContractCopies(yaml, new GsonJsonCodec(), new NioTextFiles(), dir.resolve("contracts"));
    }

    private Path onlyCopy() throws IOException {
        try (var files = Files.list(dir.resolve("contracts"))) {
            var all = files.toList();
            assertEquals(1, all.size(), all.toString());
            return all.get(0);
        }
    }

    @Test
    void aSavedCopyIsReadInsteadOfTheYaml() {
        copies().save(TEXT);
        parsed.set(0);

        assertEquals(new SnakeYamlCodec().parse(TEXT), copies().parse(TEXT));
        assertEquals(0, parsed.get());
    }

    @Test
    void withoutACopyTheYamlIsParsed() {
        assertEquals(new SnakeYamlCodec().parse(TEXT), copies().parse(TEXT));
        assertEquals(1, parsed.get());
    }

    @Test
    void theCopyOfAnotherTextIsNotUsed() {
        copies().save(TEXT);

        assertEquals(Map.of("a", 2L), copies().parse("a: 2\n"));
    }

    @Test
    void aDamagedCopyIsNotUsed() throws IOException {
        copies().save(TEXT);
        var copy = onlyCopy();
        var whole = Files.readString(copy);

        for (var damaged : List.of("", "null", "[]", whole.substring(0, whole.length() / 2), whole + "}")) {
            Files.writeString(copy, damaged);
            assertEquals(new SnakeYamlCodec().parse(TEXT), copies().parse(TEXT), damaged);
        }
        Files.write(copy, new byte[] {'{', '"', (byte) 0xff, '"', ':', '1', '}'});
        assertEquals(new SnakeYamlCodec().parse(TEXT), copies().parse(TEXT));
        Files.delete(copy);
        Files.createDirectory(copy);
        assertEquals(new SnakeYamlCodec().parse(TEXT), copies().parse(TEXT));
    }

    @Test
    void anInvalidContractIsReportedOnEveryCallFromItsCopyToo() {
        var text = "openapi: 3.0.3\ninfo: {title: J, version: '1', x-tool: j}\ntags: []\npaths: {}\n";
        copies().save(text);
        var contracts = new Contracts(copies());

        var first = assertThrows(InvalidContractException.class, () -> contracts.load(text, "jar:j/openapi.yaml"));
        var second = assertThrows(InvalidContractException.class, () -> contracts.load(text, "jar:j/openapi.yaml"));

        assertTrue(first.getMessage().contains("jar:j/openapi.yaml"), first.getMessage());
        assertEquals(first.violations(), second.violations());
        assertEquals(assertThrows(InvalidContractException.class, () -> new Contracts(new SnakeYamlCodec())
                .load(text, "x")).violations(), first.violations());
    }
}
