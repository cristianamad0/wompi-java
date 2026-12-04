package io.github.cristianamad0.wompi;

import java.net.URI;
import java.util.Objects;

/** The Wompi Colombia environments and their API addresses. */
public enum WompiEnvironment {

  /** Test environment; keys start with {@code pub_test_} and {@code prv_test_}. */
  SANDBOX(URI.create("https://sandbox.wompi.co/v1")),

  /** Real payments; keys start with {@code pub_prod_} and {@code prv_prod_}. */
  PRODUCTION(URI.create("https://production.wompi.co/v1"));

  private final URI apiBaseUrl;

  WompiEnvironment(URI apiBaseUrl) {
    this.apiBaseUrl = apiBaseUrl;
  }

  /**
   * Returns the base address of the REST API.
   *
   * @return for example {@code https://sandbox.wompi.co/v1}
   */
  public URI apiBaseUrl() {
    return apiBaseUrl;
  }

  /**
   * Finds the environment a key belongs to by its prefix.
   *
   * @param key a public or private key, for example {@code pub_test_abc123}
   * @return the environment of the key
   * @throws IllegalArgumentException if the key has no known prefix
   */
  public static WompiEnvironment fromKey(String key) {
    Objects.requireNonNull(key, "key");
    if (key.startsWith("pub_test_") || key.startsWith("prv_test_")) {
      return SANDBOX;
    }
    if (key.startsWith("pub_prod_") || key.startsWith("prv_prod_")) {
      return PRODUCTION;
    }
    throw new IllegalArgumentException("Unknown Wompi key prefix");
  }
}
