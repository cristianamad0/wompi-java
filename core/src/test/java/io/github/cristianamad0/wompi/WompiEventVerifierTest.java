package io.github.cristianamad0.wompi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WompiEventVerifierTest {

  private static final String SECRET = "test_events_abc";
  /** SHA-256 of "1234-1610641025-49201APPROVED44900001530291411test_events_abc" (Python). */
  private static final String CHECKSUM =
      "babb67fc7c38dedef75a4356e8f12bdf6c4a7bc971e599be0b5b2f335564a80c";

  private static String event(String status, String checksum) {
    return "{\n"
        + "  \"event\": \"transaction.updated\",\n"
        + "  \"data\": {\n"
        + "    \"transaction\": {\n"
        + "      \"id\": \"1234-1610641025-49201\",\n"
        + "      \"amount_in_cents\": 4490000,\n"
        + "      \"reference\": \"order-1\",\n"
        + "      \"customer_email\": \"customer@example.com\",\n"
        + "      \"currency\": \"COP\",\n"
        + "      \"payment_method_type\": \"NEQUI\",\n"
        + "      \"redirect_url\": \"https://example.com/result\",\n"
        + "      \"status\": \"" + status + "\",\n"
        + "      \"shipping_address\": null,\n"
        + "      \"payment_link_id\": null,\n"
        + "      \"status_message\": null\n"
        + "    }\n"
        + "  },\n"
        + "  \"environment\": \"test\",\n"
        + "  \"signature\": {\n"
        + "    \"properties\": [\n"
        + "      \"transaction.id\",\n"
        + "      \"transaction.status\",\n"
        + "      \"transaction.amount_in_cents\"\n"
        + "    ],\n"
        + "    \"checksum\": \"" + checksum + "\"\n"
        + "  },\n"
        + "  \"timestamp\": 1530291411,\n"
        + "  \"sent_at\": \"2018-07-20T16:45:05.000Z\"\n"
        + "}";
  }

  private final WompiEventVerifier verifier = new WompiEventVerifier(SECRET);

  @Test
  void acceptsAGenuineEventAndReadsTheTransaction() {
    WompiEvent event = verifier.verify(event("APPROVED", CHECKSUM.toUpperCase()));
    assertTrue(event.isTransactionUpdate());
    assertEquals("test", event.environment());
    assertEquals(1_530_291_411L, event.timestamp());
    WompiTransaction tx = event.transaction().orElseThrow();
    assertEquals("1234-1610641025-49201", tx.id());
    assertEquals("order-1", tx.reference());
    assertEquals(4_490_000L, tx.amountInCents());
    assertEquals("NEQUI", tx.paymentMethodType());
    assertEquals(null, tx.statusMessage());
    assertTrue(tx.isApproved());
  }

  @Test
  void rejectsATamperedEvent() {
    InvalidEventException error =
        assertThrows(InvalidEventException.class, () -> verifier.verify(event("DECLINED", CHECKSUM)));
    assertEquals("Event checksum does not match", error.getMessage());
  }

  @Test
  void rejectsTheWrongSecret() {
    assertFalse(new WompiEventVerifier("other_secret").isValid(event("APPROVED", CHECKSUM), null));
  }

  @Test
  void headerChecksumTakesPriority() {
    assertTrue(verifier.isValid(event("APPROVED", "not-the-checksum"), CHECKSUM));
    assertFalse(verifier.isValid(event("APPROVED", CHECKSUM), "not-the-checksum"));
  }

  @Test
  void rejectsMalformedEvents() {
    assertFalse(verifier.isValid("not json", null));
    assertFalse(verifier.isValid("{\"event\":\"x\"}", null));
    String missingProperty = event("APPROVED", CHECKSUM).replace("\"transaction.id\"", "\"transaction.nope\"");
    assertFalse(verifier.isValid(missingProperty, null));
    String stringTimestamp = event("APPROVED", CHECKSUM).replace("1530291411", "\"1530291411\"");
    assertFalse(verifier.isValid(stringTimestamp, null));
  }

  @Test
  void errorMessagesDoNotRepeatLineBreaksOrLongTextFromTheBody() {
    String forged =
        event("APPROVED", CHECKSUM)
            .replace("\"transaction.id\"", "\"x\\nWARN fake log line" + "y".repeat(300) + "\"");
    InvalidEventException e =
        assertThrows(InvalidEventException.class, () -> verifier.verify(forged));
    assertFalse(e.getMessage().contains("\n"));
    assertTrue(e.getMessage().startsWith("Signed property not found: x?WARN fake log line"));
    assertTrue(e.getMessage().length() < 160);
  }

  @Test
  void signsBooleanAndDecimalValuesAsWritten() {
    // SHA-256 of "true12.501530291411test_events_abc" (Python).
    String body =
        "{\"event\":\"custom.event\",\"data\":{\"a\":{\"ok\":true},\"b\":12.50},"
            + "\"signature\":{\"properties\":[\"a.ok\",\"b\"],"
            + "\"checksum\":\"3f0e42179877579b6cd54886cf6796747395b7074957b57287cb7dc70ff3d1fa\"},"
            + "\"timestamp\":1530291411}";
    WompiEvent event = verifier.verify(body);
    assertEquals("custom.event", event.type());
    assertTrue(event.transaction().isEmpty());
  }
}
