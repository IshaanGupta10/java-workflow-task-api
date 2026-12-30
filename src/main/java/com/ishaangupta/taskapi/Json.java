package com.ishaangupta.taskapi;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minimal JSON support for flat objects (string/number/boolean/null values),
 * which is all this API accepts. Writing is fully escaped.
 */
public final class Json {
    private Json() {}

    public static Map<String, Object> parseObject(String text) {
        if (text == null || text.isBlank()) return new LinkedHashMap<>();
        Parser parser = new Parser(text.trim());
        Map<String, Object> result = parser.object();
        parser.skipWhitespace();
        if (!parser.atEnd()) throw ApiException.validation("Invalid JSON body");
        return result;
    }

    public static String escape(String value) {
        if (value == null) return "null";
        StringBuilder out = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
            }
        }
        return out.append('"').toString();
    }

    public static String taskToJson(Task task) {
        return "{"
                + "\"id\":" + escape(task.getId().toString())
                + ",\"title\":" + escape(task.getTitle())
                + ",\"description\":" + escape(task.getDescription())
                + ",\"status\":" + escape(task.getStatus().name())
                + ",\"priority\":" + escape(task.getPriority().name())
                + ",\"dueDate\":" + (task.getDueDate() == null ? "null" : escape(task.getDueDate().toString()))
                + ",\"createdAt\":" + escape(task.getCreatedAt().toString())
                + ",\"updatedAt\":" + escape(task.getUpdatedAt().toString())
                + "}";
    }

    public static String errorToJson(String code, String message) {
        return "{\"error\":{\"code\":" + escape(code)
                + ",\"message\":" + escape(message) + "}}";
    }

    private static final class Parser {
        private final String text;
        private int pos;

        Parser(String text) { this.text = text; }

        boolean atEnd() { return pos >= text.length(); }

        void skipWhitespace() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++;
        }

        Map<String, Object> object() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (peek() == '}') { pos++; return map; }
            while (true) {
                skipWhitespace();
                String key = string();
                skipWhitespace();
                expect(':');
                map.put(key, value());
                skipWhitespace();
                char next = next();
                if (next == '}') return map;
                if (next != ',') throw invalid();
            }
        }

        private Object value() {
            skipWhitespace();
            char c = peek();
            if (c == '"') return string();
            if (text.startsWith("null", pos)) { pos += 4; return null; }
            if (text.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
            if (text.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
            int start = pos;
            while (pos < text.length() && "-+0123456789.eE".indexOf(text.charAt(pos)) >= 0) pos++;
            if (start == pos) throw invalid();
            try {
                return Double.parseDouble(text.substring(start, pos));
            } catch (NumberFormatException e) {
                throw invalid();
            }
        }

        private String string() {
            expect('"');
            StringBuilder out = new StringBuilder();
            while (pos < text.length()) {
                char c = text.charAt(pos++);
                if (c == '"') return out.toString();
                if (c == '\\' && pos < text.length()) {
                    char esc = text.charAt(pos++);
                    switch (esc) {
                        case 'n': out.append('\n'); break;
                        case 'r': out.append('\r'); break;
                        case 't': out.append('\t'); break;
                        case 'u':
                            if (pos + 4 > text.length()) throw invalid();
                            out.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                            pos += 4;
                            break;
                        default: out.append(esc);
                    }
                } else {
                    out.append(c);
                }
            }
            throw invalid();
        }

        private char peek() {
            if (atEnd()) throw invalid();
            return text.charAt(pos);
        }

        private char next() {
            if (atEnd()) throw invalid();
            return text.charAt(pos++);
        }

        private void expect(char expected) {
            skipWhitespace();
            if (atEnd() || text.charAt(pos) != expected) throw invalid();
            pos++;
        }

        private ApiException invalid() {
            return ApiException.validation("Invalid JSON body");
        }
    }
}
