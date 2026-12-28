package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal defensive JSON reader for the ollama.com endpoints.
 *
 * <p>Nothing in a response is trusted outright, and every rejection has to be
 * able to say what it saw: these endpoints have changed shape without warning,
 * and a parser that silently drops values turns a units mistake into "the API
 * changed".</p>
 */
public final class Json {
  private static final int MAX_DEPTH = 64;

  private Json() {}

  public static final class JsonParseException extends RuntimeException {
    public JsonParseException(String message) {
      super(message);
    }
  }

  public static Object parse(String text) {
    if (text == null) throw new JsonParseException("JSON body is absent.");
    Parser parser = new Parser(text);
    Object value = parser.parseValue(0);
    parser.skipWhitespace();
    if (!parser.atEnd()) {
      throw new JsonParseException("Unexpected trailing data at position " + parser.position + ".");
    }
    return value;
  }

  public static boolean hasField(Object source, String key) {
    return source instanceof Map<?, ?> map && map.containsKey(key);
  }

  public static Object readField(Object source, String key) {
    if (!(source instanceof Map<?, ?> map)) return null;
    return map.get(key);
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> readObject(Object source, String key) {
    Object value = readField(source, key);
    return isObject(value) ? (Map<String, Object>) value : null;
  }

  public static boolean isObject(Object value) {
    return value instanceof Map<?, ?>;
  }

  /** Numbers the wire sends as strings are accepted; anything else is rejected. */
  public static Double toNumber(Object value) {
    double number;
    if (value instanceof Number) {
      number = ((Number) value).doubleValue();
    } else if (value instanceof String) {
      String trimmed = ((String) value).trim();
      if (trimmed.isEmpty()) return null;
      try {
        number = Double.parseDouble(trimmed);
      } catch (NumberFormatException e) {
        return null;
      }
    } else {
      return null;
    }
    return Double.isFinite(number) ? number : null;
  }

  public static Instant toDate(Object value) {
    if (!(value instanceof String)) return null;
    String text = ((String) value).trim();
    if (text.isEmpty()) return null;
    try {
      return Instant.parse(text);
    } catch (DateTimeParseException ignored) {
      try {
        return OffsetDateTime.parse(text).toInstant();
      } catch (DateTimeParseException ignoredAgain) {
        return null;
      }
    }
  }

  public static double clamp01(double value) {
    return Math.min(1.0, Math.max(0.0, value));
  }

  /** Renders a rejected value for an error message, keeping it short and quoted. */
  public static String describe(Object value) {
    if (value == null) return "null";
    if (value instanceof String) {
      String string = (String) value;
      String shortened = string.length() > 40 ? string.substring(0, 40) + "…" : string;
      return "\"" + shortened + "\"";
    }
    if (value instanceof Number || value instanceof Boolean) return String.valueOf(value);
    if (value instanceof List<?>) return "an array of " + ((List<?>) value).size();
    if (value instanceof Map<?, ?>) return "an object";
    return String.valueOf(value);
  }

  public static String formatKeys(Collection<String> keys) {
    if (keys.isEmpty()) return "none";
    List<String> rendered = new ArrayList<>();
    for (String key : keys) rendered.add("`" + key + "`");
    return String.join(", ", rendered);
  }

  private static final class Parser {
    private final String text;
    private int position;

    Parser(String text) {
      this.text = text;
    }

    boolean atEnd() {
      return position >= text.length();
    }

    void skipWhitespace() {
      while (!atEnd()) {
        char c = text.charAt(position);
        if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
          position++;
        } else {
          break;
        }
      }
    }

    Object parseValue(int depth) {
      if (depth > MAX_DEPTH) {
        throw error("JSON nesting is too deep.");
      }
      skipWhitespace();
      if (atEnd()) throw error("Unexpected end of JSON.");
      char c = text.charAt(position);
      switch (c) {
        case '{':
          return parseObject(depth);
        case '[':
          return parseArray(depth);
        case '"':
          return parseString();
        case 't':
          expectLiteral("true");
          return Boolean.TRUE;
        case 'f':
          expectLiteral("false");
          return Boolean.FALSE;
        case 'n':
          expectLiteral("null");
          return null;
        default:
          if (c == '-' || (c >= '0' && c <= '9')) return parseNumber();
          throw error("Unexpected character '" + c + "'.");
      }
    }

    private Map<String, Object> parseObject(int depth) {
      Map<String, Object> result = new LinkedHashMap<>();
      position++; // {
      skipWhitespace();
      if (!atEnd() && text.charAt(position) == '}') {
        position++;
        return result;
      }
      while (true) {
        skipWhitespace();
        if (atEnd() || text.charAt(position) != '"') throw error("Expected an object key.");
        String key = parseString();
        skipWhitespace();
        if (atEnd() || text.charAt(position) != ':') throw error("Expected ':' after object key.");
        position++;
        Object value = parseValue(depth + 1);
        result.put(key, value);
        skipWhitespace();
        if (atEnd()) throw error("Unterminated object.");
        char c = text.charAt(position++);
        if (c == '}') return result;
        if (c != ',') throw error("Expected ',' or '}' in object.");
      }
    }

    private List<Object> parseArray(int depth) {
      List<Object> result = new ArrayList<>();
      position++; // [
      skipWhitespace();
      if (!atEnd() && text.charAt(position) == ']') {
        position++;
        return result;
      }
      while (true) {
        result.add(parseValue(depth + 1));
        skipWhitespace();
        if (atEnd()) throw error("Unterminated array.");
        char c = text.charAt(position++);
        if (c == ']') return result;
        if (c != ',') throw error("Expected ',' or ']' in array.");
      }
    }

    private String parseString() {
      position++; // opening quote
      StringBuilder result = new StringBuilder();
      while (!atEnd()) {
        char c = text.charAt(position++);
        if (c == '"') return result.toString();
        if (c == '\\') {
          if (atEnd()) throw error("Unterminated escape sequence.");
          char escape = text.charAt(position++);
          switch (escape) {
            case '"':
              result.append('"');
              break;
            case '\\':
              result.append('\\');
              break;
            case '/':
              result.append('/');
              break;
            case 'b':
              result.append('\b');
              break;
            case 'f':
              result.append('\f');
              break;
            case 'n':
              result.append('\n');
              break;
            case 'r':
              result.append('\r');
              break;
            case 't':
              result.append('\t');
              break;
            case 'u':
              if (position + 4 > text.length()) throw error("Incomplete \\u escape.");
              String hex = text.substring(position, position + 4);
              try {
                result.append((char) Integer.parseInt(hex, 16));
              } catch (NumberFormatException e) {
                throw error("Invalid \\u escape \\u" + hex + ".");
              }
              position += 4;
              break;
            default:
              throw error("Invalid escape \\" + escape + ".");
          }
        } else if (c < 0x20) {
          throw error("Unescaped control character in string.");
        } else {
          result.append(c);
        }
      }
      throw error("Unterminated string.");
    }

    private Double parseNumber() {
      int start = position;
      if (!atEnd() && text.charAt(position) == '-') position++;
      if (atEnd()) throw error("Incomplete number.");
      if (text.charAt(position) == '0') {
        position++;
      } else if (text.charAt(position) >= '1' && text.charAt(position) <= '9') {
        while (!atEnd() && Character.isDigit(text.charAt(position))) position++;
      } else {
        throw error("Invalid number.");
      }
      if (!atEnd() && text.charAt(position) == '.') {
        position++;
        int digits = position;
        while (!atEnd() && Character.isDigit(text.charAt(position))) position++;
        if (position == digits) throw error("Invalid number fraction.");
      }
      if (!atEnd() && (text.charAt(position) == 'e' || text.charAt(position) == 'E')) {
        position++;
        if (!atEnd() && (text.charAt(position) == '+' || text.charAt(position) == '-')) position++;
        int digits = position;
        while (!atEnd() && Character.isDigit(text.charAt(position))) position++;
        if (position == digits) throw error("Invalid number exponent.");
      }
      String token = text.substring(start, position);
      try {
        return Double.valueOf(token);
      } catch (NumberFormatException e) {
        throw error("Invalid number " + token + ".");
      }
    }

    private void expectLiteral(String literal) {
      if (!text.startsWith(literal, position)) throw error("Expected " + literal + ".");
      position += literal.length();
    }

    private JsonParseException error(String message) {
      return new JsonParseException(message + " (position " + position + ")");
    }
  }
}
