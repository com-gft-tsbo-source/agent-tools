package com.gft.tsbo.agenttools.common.adapter.json;

import com.gft.tsbo.agenttools.common.port.JsonCodec;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** JSON via gson's streaming and tree API; no reflection-based binding. */
public final class GsonJsonCodec implements JsonCodec {

    @Override
    public Object parse(String text) {
        try {
            var reader = new JsonReader(new StringReader(text));
            reader.setStrictness(Strictness.STRICT);
            var element = JsonParser.parseReader(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IllegalArgumentException("Unexpected content after the JSON value.");
            }
            return toTree(element);
        } catch (JsonParseException | IOException | IllegalStateException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    @Override
    public String write(Object tree) {
        return write(tree, "");
    }

    @Override
    public String writePretty(Object tree) {
        return write(tree, "  ");
    }

    private static String write(Object tree, String indent) {
        var out = new StringWriter();
        try (var writer = new JsonWriter(out)) {
            writer.setIndent(indent);
            writer.setHtmlSafe(false);
            writer.setSerializeNulls(true);
            writeValue(writer, tree);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toString();
    }

    private static Object toTree(JsonElement element) {
        if (element.isJsonNull()) {
            return null;
        }
        if (element instanceof JsonObject object) {
            var map = new LinkedHashMap<String, Object>();
            object.entrySet().forEach(e -> map.put(e.getKey(), toTree(e.getValue())));
            return map;
        }
        if (element instanceof JsonArray array) {
            var list = new ArrayList<>(array.size());
            array.forEach(e -> list.add(toTree(e)));
            return list;
        }
        var primitive = element.getAsJsonPrimitive();
        if (primitive.isBoolean()) {
            return primitive.getAsBoolean();
        }
        if (primitive.isNumber()) {
            var number = new BigDecimal(primitive.getAsString());
            try {
                return number.longValueExact();
            } catch (ArithmeticException notIntegral) {
                return number.doubleValue();
            }
        }
        return primitive.getAsString();
    }

    private static void writeValue(JsonWriter writer, Object value) throws IOException {
        switch (value) {
            case null -> writer.nullValue();
            case String s -> writer.value(s);
            case Boolean b -> writer.value(b);
            case Number n -> writer.value(n);
            case Optional<?> o -> writeValue(writer, o.orElse(null));
            case Enum<?> e -> writer.value(e.name().toLowerCase(Locale.ROOT).replace('_', '-'));
            case Map<?, ?> map -> {
                writer.beginObject();
                for (var entry : map.entrySet()) {
                    writer.name(String.valueOf(entry.getKey()));
                    writeValue(writer, entry.getValue());
                }
                writer.endObject();
            }
            case Iterable<?> items -> {
                writer.beginArray();
                for (var item : items) {
                    writeValue(writer, item);
                }
                writer.endArray();
            }
            case Object[] items -> {
                writer.beginArray();
                for (var item : items) {
                    writeValue(writer, item);
                }
                writer.endArray();
            }
            case Record r -> {
                writer.beginObject();
                for (var component : r.getClass().getRecordComponents()) {
                    writer.name(component.getName());
                    writeValue(writer, accessor(r, component));
                }
                writer.endObject();
            }
            default -> writer.value(value.toString());
        }
    }

    private static Object accessor(Record r, java.lang.reflect.RecordComponent component) {
        try {
            var method = component.getAccessor();
            method.setAccessible(true);
            return method.invoke(r);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Cannot read " + component.getName() + " of " + r.getClass(), e);
        }
    }
}
