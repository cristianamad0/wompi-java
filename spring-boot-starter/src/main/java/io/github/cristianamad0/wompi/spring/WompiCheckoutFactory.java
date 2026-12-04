package io.github.cristianamad0.wompi.spring;

import io.github.cristianamad0.wompi.WompiCheckout;
import java.util.Objects;

/**
 * Creates checkout builders that already carry the public key and the integrity secret from the
 * configuration.
 *
 * <pre>{@code
 * URI link = checkouts.newCheckout()
 *     .reference(order.id())
 *     .amountInCents(order.totalInCents())
 *     .build()
 *     .uri();
 * }</pre>
 */
public class WompiCheckoutFactory {

  private final String publicKey;
  private final String integritySecret;

  /**
   * Creates the factory.
   *
   * @param publicKey the public key
   * @param integritySecret the integrity secret
   */
  public WompiCheckoutFactory(String publicKey, String integritySecret) {
    this.publicKey = Objects.requireNonNull(publicKey, "publicKey");
    this.integritySecret = Objects.requireNonNull(integritySecret, "integritySecret");
  }

  /**
   * Starts a new checkout link.
   *
   * @return a builder with the keys set and currency {@code COP}
   */
  public WompiCheckout.Builder newCheckout() {
    return WompiCheckout.builder(publicKey, integritySecret);
  }
}
