package io.github.cristianamad0.wompi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonTest {

  @Test
  void parsesAllValueTypes() {
    Map<?, ?> map =
        (Map<?, ?>)
            Json.parse(
                "{\"s\":\"a\\\"b\\u00e1\\n\",\"i\":-42,\"d\":12.50,\"e\":1e3,"
                    + "\"t\":true,\"f\":false,\"n\":null,\"l\":[1,[2],{}]}");
    assertEquals("a\"bá\n", map.get("s"));
    assertEquals(-42L, map.get("i"));
    assertEquals(new BigDecimal("12.50"), map.get("d"));
    assertEquals("12.50", Json.asText(map.get("d")));
    assertEquals("1000", Json.asText(map.get("e")));
    assertEquals(Boolean.TRUE, map.get("t"));
    assertEquals(Boolean.FALSE, map.get("f"));
    assertEquals(null, map.get("n"));
    assertEquals(Arrays.asList(1L, List.of(2L), Map.of()), map.get("l"));
  }

  @Test
  void keepsHugeIntegersExact() {
    assertEquals(new BigDecimal("123456789012345678901234567890"), Json.parse("123456789012345678901234567890"));
  }

  @Test
  void rejectsInvalidJson() {
    for (String bad :
        List.of("", "{", "{\"a\":}", "[1,]", "01", "\"abc", "{\"a\":1}x", "tru", "{a:1}", "1.")) {
      assertThrows(IllegalArgumentException.class, () -> Json.parse(bad));
    }
  }

  @Test
  void rejectsVeryDeepNesting() {
    String deep = "[".repeat(100) + "]".repeat(100);
    assertThrows(IllegalArgumentException.class, () -> Json.parse(deep));
  }
}
