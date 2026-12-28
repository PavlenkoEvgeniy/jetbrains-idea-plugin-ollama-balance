package dev.pavlenkoevgeniy.ollamabalance.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;
import java.util.Map;
import org.junit.Test;

public class JsonTest {
  @Test
  public void parsesNestedObjectsArraysEscapesAndNumbers() {
    Object parsed = Json.parse(
        "{\"a\":{\"b\":[1,2.5,-3e2,true,false,null,\"x\\n\\u043f\\u0440\\u0438\\u0432\\u0435\\u0442\"]},\"c\":\"\\\"quoted\\\"\"}");
    Map<String, Object> root = (Map<String, Object>) parsed;
    Map<String, Object> a = Json.readObject(root, "a");
    List<Object> b = (List<Object>) Json.readField(a, "b");
    assertEquals(1.0, ((Number) b.get(0)).doubleValue(), 0.0);
    assertEquals(2.5, ((Number) b.get(1)).doubleValue(), 0.0);
    assertEquals(-300.0, ((Number) b.get(2)).doubleValue(), 0.0);
    assertEquals(Boolean.TRUE, b.get(3));
    assertEquals(Boolean.FALSE, b.get(4));
    assertNull(b.get(5));
    assertEquals("x\nпривет", b.get(6));
    assertEquals("\"quoted\"", Json.readField(root, "c"));
  }

  @Test
  public void distinguishesAbsentFieldsFromPresentNulls() {
    Object parsed = Json.parse("{\"present\":null}");
    assertTrue(Json.hasField(parsed, "present"));
    assertFalse(Json.hasField(parsed, "absent"));
    assertNull(Json.readField(parsed, "absent"));
    assertNull(Json.readObject(parsed, "present"));
  }

  @Test
  public void toNumberAcceptsNumericStringsAndRejectsGarbage() {
    assertEquals(72.5, Json.toNumber(" 72.5 "), 0.0);
    assertEquals(100.0, Json.toNumber(100), 0.0);
    assertNull(Json.toNumber(""));
    assertNull(Json.toNumber("soon"));
    assertNull(Json.toNumber(null));
    assertNull(Json.toNumber(Boolean.TRUE));
  }

  @Test
  public void toDateAcceptsIsoInstantsAndOffsets() {
    assertEquals("2026-10-15T09:30:00Z", Json.toDate("2026-10-15T09:30:00Z").toString());
    assertEquals("2026-10-15T07:30:00Z", Json.toDate("2026-10-15T10:30:00+03:00").toString());
    assertNull(Json.toDate("not-a-date"));
    assertNull(Json.toDate(123));
  }

  @Test
  public void describeKeepsDiagnosticsShortAndQuoted() {
    assertEquals("null", Json.describe(null));
    assertEquals("\"abc\"", Json.describe("abc"));
    assertEquals("\"" + "x".repeat(40) + "…\"", Json.describe("x".repeat(50)));
    assertEquals("an array of 2", Json.describe(List.of(1, 2)));
    assertEquals("an object", Json.describe(Map.of("a", 1)));
  }

  @Test
  public void formatKeysRendersNoneAndBackticks() {
    assertEquals("none", Json.formatKeys(List.of()));
    assertEquals("`a`, `b`", Json.formatKeys(List.of("a", "b")));
  }

  @Test
  public void rejectsMalformedJson() {
    for (String bad : new String[] {"", "{", "[1,]", "{\"a\":}", "\"unterminated", "true false", "{\"a\":01}"}) {
      try {
        Json.parse(bad);
        fail("Expected malformed JSON to be rejected: " + bad);
      } catch (Json.JsonParseException expected) {
        // expected
      }
    }
  }
}
