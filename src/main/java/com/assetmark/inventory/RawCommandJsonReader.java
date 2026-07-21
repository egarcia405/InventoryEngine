package com.assetmark.inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads a JSON array of command objects — the shape used in the exercise's example input — into
 * {@link RawCommand} instances.
 *
 * <p>Deliberately minimal: it understands exactly a flat {@code {commandId, type, sku, quantity,
 * orderId}} object shape, string/integer/{@code null} values, and whitespace between tokens.
 * It is not a general-purpose JSON parser, and exists so the exercise's example input can be fed
 * in as literal JSON rather than hand-built {@code RawCommand} objects.
 */
public final class RawCommandJsonReader {

    private final String json;
    private int pos;

    private RawCommandJsonReader(String json) {
        this.json = json;
    }

    public static List<RawCommand> read(String json) {
        return new RawCommandJsonReader(json).readArray();
    }

    private List<RawCommand> readArray() {
        List<RawCommand> commands = new ArrayList<>();
        skipWhitespace();
        expect('[');
        skipWhitespace();
        if (peek() == ']') {
            pos++;
            return commands;
        }
        while (true) {
            commands.add(readCommandObject());
            skipWhitespace();
            char c = next();
            if (c == ']') {
                return commands;
            }
            if (c != ',') {
                throw new IllegalArgumentException("Expected ',' or ']' at position " + (pos - 1));
            }
            skipWhitespace();
        }
    }

    private RawCommand readCommandObject() {
        String commandId = null;
        String type = null;
        String sku = null;
        Integer quantity = null;
        String orderId = null;

        skipWhitespace();
        expect('{');
        skipWhitespace();
        if (peek() == '}') {
            pos++;
            return new RawCommand(null, null, null, null, null);
        }
        while (true) {
            skipWhitespace();
            String key = readString();
            skipWhitespace();
            expect(':');
            skipWhitespace();
            Object value = readValue();
            switch (key) {
                case "commandId" -> commandId = (String) value;
                case "type" -> type = (String) value;
                case "sku" -> sku = (String) value;
                case "quantity" -> quantity = (Integer) value;
                case "orderId" -> orderId = (String) value;
                // Fail fast on anything outside the known shape rather than silently ignoring
                // it — a typo'd field name would otherwise disappear without a trace.
                default -> throw new IllegalArgumentException("Unrecognized field \"" + key + "\"");
            }
            skipWhitespace();
            char c = next();
            if (c == '}') {
                break;
            }
            if (c != ',') {
                throw new IllegalArgumentException("Expected ',' or '}' at position " + (pos - 1));
            }
        }
        return new RawCommand(commandId, type, sku, quantity, orderId);
    }

    private Object readValue() {
        char c = peek();
        if (c == '"') {
            return readString();
        }
        if (c == 'n') {
            expectLiteral("null");
            return null;
        }
        return readInteger();
    }

    private String readString() {
        expect('"');
        StringBuilder value = new StringBuilder();
        while (true) {
            char c = next();
            if (c == '"') {
                return value.toString();
            }
            // Minimal escape handling: keep the character after a backslash as-is (so `\"` and
            // `\\` work). Full JSON unicode escapes are out of scope for this reader.
            value.append(c == '\\' ? next() : c);
        }
    }

    private Integer readInteger() {
        int start = pos;
        if (peek() == '-') {
            pos++;
        }
        while (pos < json.length() && Character.isDigit(json.charAt(pos))) {
            pos++;
        }
        if (pos == start || (pos == start + 1 && json.charAt(start) == '-')) {
            throw new IllegalArgumentException("Expected a value at position " + pos);
        }
        return Integer.parseInt(json.substring(start, pos));
    }

    private void expect(char expected) {
        char actual = next();
        if (actual != expected) {
            throw new IllegalArgumentException(
                    "Expected '" + expected + "' but found '" + actual + "' at position " + (pos - 1));
        }
    }

    private void expectLiteral(String literal) {
        if (!json.startsWith(literal, pos)) {
            throw new IllegalArgumentException("Expected '" + literal + "' at position " + pos);
        }
        pos += literal.length();
    }

    private char next() {
        // Bounds-checked deliberately: without this, truncated input would surface as a raw
        // StringIndexOutOfBoundsException instead of a clear, consistent parse error.
        if (pos >= json.length()) {
            throw new IllegalArgumentException("Unexpected end of input");
        }
        return json.charAt(pos++);
    }

    private char peek() {
        if (pos >= json.length()) {
            throw new IllegalArgumentException("Unexpected end of input");
        }
        return json.charAt(pos);
    }

    private void skipWhitespace() {
        while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) {
            pos++;
        }
    }
}
