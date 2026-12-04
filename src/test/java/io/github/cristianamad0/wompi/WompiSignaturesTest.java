package io.github.cristianamad0.wompi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Expected values were computed independently with Python's hashlib. */
class WompiSignaturesTest {

  @Test
  void integritySignature() {
    assertEquals(
        "f7ba75ceee70d3435296da2f15fc0f95c00dd2b6f0f94da933c6bc0e00596ccd",
        WompiSignatures.integrity("sk8-438k4-xmxm392-sn2m", 2_490_000, "COP", "test_integrity_abc"));
  }

  @Test
  void integritySignatureWithExpiration() {
    Instant expiration = Instant.parse("2026-06-09T20:28:50Z");
    assertEquals("2026-06-09T20:28:50.000Z", WompiSignatures.formatExpirationTime(expiration));
    assertEquals(
        "0ae4b256c7fde59e907a1909c226aeb316b587868eeae02e6e99d9d3bd77dc76",
        WompiSignatures.integrity(
            "sk8-438k4-xmxm392-sn2m", 2_490_000, "COP", expiration, "test_integrity_abc"));
  }

  @Test
  void eventChecksum() {
    assertEquals(
        "babb67fc7c38dedef75a4356e8f12bdf6c4a7bc971e599be0b5b2f335564a80c",
        WompiSignatures.eventChecksum(
            "1234-1610641025-49201APPROVED4490000", 1_530_291_411L, "test_events_abc"));
  }

  @Test
  void matchesIgnoresCaseAndRejectsNull() {
    String sum = "babb67fc7c38dedef75a4356e8f12bdf6c4a7bc971e599be0b5b2f335564a80c";
    assertTrue(WompiSignatures.matches(sum, sum.toUpperCase()));
    assertFalse(WompiSignatures.matches(sum, sum.replace('a', 'b')));
    assertFalse(WompiSignatures.matches(sum, null));
  }

  @Test
  void rejectsEmptyInputs() {
    assertThrows(
        IllegalArgumentException.class, () -> WompiSignatures.integrity("", 100, "COP", "s"));
    assertThrows(
        IllegalArgumentException.class, () -> WompiSignatures.integrity("ref", 100, "COP", ""));
  }

  @Test
  void environmentFromKey() {
    assertEquals(WompiEnvironment.SANDBOX, WompiEnvironment.fromKey("pub_test_abc"));
    assertEquals(WompiEnvironment.PRODUCTION, WompiEnvironment.fromKey("prv_prod_abc"));
    assertThrows(IllegalArgumentException.class, () -> WompiEnvironment.fromKey("abc"));
  }

  @Test
  void transactionStatus() {
    assertEquals(TransactionStatus.APPROVED, TransactionStatus.of("APPROVED"));
    assertEquals(TransactionStatus.UNKNOWN, TransactionStatus.of("SOMETHING_NEW"));
    assertEquals(TransactionStatus.UNKNOWN, TransactionStatus.of("UNKNOWN"));
    assertTrue(TransactionStatus.DECLINED.isFinal());
    assertFalse(TransactionStatus.PENDING.isFinal());
  }
}
