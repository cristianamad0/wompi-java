package io.github.cristianamad0.wompi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class WompiCheckoutTest {

  @Test
  void buildsASignedLink() {
    WompiCheckout checkout =
        WompiCheckout.builder("pub_test_abc", "test_integrity_abc")
            .reference("sk8-438k4-xmxm392-sn2m")
            .amountInCents(2_490_000)
            .redirectUrl("https://example.com/result?from=checkout")
            .customerEmail("ana maria@example.com")
            .build();
    assertEquals(
        "f7ba75ceee70d3435296da2f15fc0f95c00dd2b6f0f94da933c6bc0e00596ccd",
        checkout.integritySignature());
    assertEquals(
        "https://checkout.wompi.co/p/?public-key=pub_test_abc&currency=COP"
            + "&amount-in-cents=2490000&reference=sk8-438k4-xmxm392-sn2m"
            + "&signature:integrity=f7ba75ceee70d3435296da2f15fc0f95c00dd2b6f0f94da933c6bc0e00596ccd"
            + "&redirect-url=https%3A%2F%2Fexample.com%2Fresult%3Ffrom%3Dcheckout"
            + "&customer-data:email=ana%20maria%40example.com",
        checkout.uri().toString());
    assertFalse(checkout.uri().toString().contains("test_integrity_abc"));
  }

  @Test
  void expirationIsSignedAndSent() {
    WompiCheckout checkout =
        WompiCheckout.builder("pub_test_abc", "test_integrity_abc")
            .reference("sk8-438k4-xmxm392-sn2m")
            .amountInCents(2_490_000)
            .expirationTime(Instant.parse("2026-06-09T20:28:50Z"))
            .build();
    assertEquals(
        "0ae4b256c7fde59e907a1909c226aeb316b587868eeae02e6e99d9d3bd77dc76",
        checkout.integritySignature());
    assertEquals("2026-06-09T20:28:50.000Z", checkout.parameters().get("expiration-time"));
  }

  @Test
  void requiresReferenceAndPositiveAmount() {
    assertThrows(
        IllegalStateException.class,
        () -> WompiCheckout.builder("pub_test_abc", "s").amountInCents(100).build());
    assertThrows(
        IllegalStateException.class,
        () -> WompiCheckout.builder("pub_test_abc", "s").reference("r").build());
    assertThrows(IllegalArgumentException.class, () -> WompiCheckout.builder("", "s"));
  }

  @Test
  void signedParametersCannotBeOverridden() {
    WompiCheckout.Builder builder = WompiCheckout.builder("pub_test_abc", "s");
    assertThrows(IllegalArgumentException.class, () -> builder.parameter("amount-in-cents", "1"));
    builder.parameter("shipping-address:city", "Cali");
    assertTrue(
        builder.reference("r").amountInCents(100).build().uri().toString()
            .endsWith("&shipping-address:city=Cali"));
  }
}
