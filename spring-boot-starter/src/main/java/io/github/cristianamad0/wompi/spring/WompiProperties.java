package io.github.cristianamad0.wompi.spring;

import io.github.cristianamad0.wompi.WompiEnvironment;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings under {@code wompi.*}. Put the keys and secrets in environment variables, never in
 * files under version control:
 *
 * <pre>
 * wompi.public-key=${WOMPI_PUBLIC_KEY}
 * wompi.integrity-secret=${WOMPI_INTEGRITY_SECRET}
 * wompi.events-secret=${WOMPI_EVENTS_SECRET}
 * wompi.webhook.enabled=true
 * </pre>
 */
@ConfigurationProperties(prefix = "wompi")
public class WompiProperties {

  /** Public key, {@code pub_test_...} or {@code pub_prod_...}. */
  private String publicKey;

  /** Integrity secret, used to sign checkout links. */
  private String integritySecret;

  /** Events secret, used to verify webhook events. */
  private String eventsSecret;

  /** Environment; if not set, it is taken from the public key prefix. */
  private WompiEnvironment environment;

  /** Webhook endpoint settings. */
  private final Webhook webhook = new Webhook();

  /**
   * Returns the public key.
   *
   * @return the public key, or null
   */
  public String getPublicKey() {
    return publicKey;
  }

  /**
   * Sets the public key.
   *
   * @param publicKey {@code pub_test_...} or {@code pub_prod_...}
   */
  public void setPublicKey(String publicKey) {
    this.publicKey = publicKey;
  }

  /**
   * Returns the integrity secret.
   *
   * @return the secret, or null
   */
  public String getIntegritySecret() {
    return integritySecret;
  }

  /**
   * Sets the integrity secret.
   *
   * @param integritySecret the secret from the Wompi dashboard
   */
  public void setIntegritySecret(String integritySecret) {
    this.integritySecret = integritySecret;
  }

  /**
   * Returns the events secret.
   *
   * @return the secret, or null
   */
  public String getEventsSecret() {
    return eventsSecret;
  }

  /**
   * Sets the events secret.
   *
   * @param eventsSecret the secret from the Wompi dashboard
   */
  public void setEventsSecret(String eventsSecret) {
    this.eventsSecret = eventsSecret;
  }

  /**
   * Returns the configured environment.
   *
   * @return the environment, or null to use the public key prefix
   */
  public WompiEnvironment getEnvironment() {
    return environment;
  }

  /**
   * Sets the environment explicitly.
   *
   * @param environment {@code SANDBOX} or {@code PRODUCTION}
   */
  public void setEnvironment(WompiEnvironment environment) {
    this.environment = environment;
  }

  /**
   * Returns the webhook settings.
   *
   * @return the webhook settings
   */
  public Webhook getWebhook() {
    return webhook;
  }

  /**
   * Returns the environment to use: the configured one, or the one of the public key.
   *
   * @return the environment
   * @throws IllegalStateException if neither is available
   */
  public WompiEnvironment resolvedEnvironment() {
    if (environment != null) {
      return environment;
    }
    if (publicKey == null || publicKey.isBlank()) {
      throw new IllegalStateException("Set wompi.public-key or wompi.environment");
    }
    return WompiEnvironment.fromKey(publicKey);
  }

  /** Settings under {@code wompi.webhook.*}. */
  public static class Webhook {

    /** Whether to expose the webhook endpoint. Off by default. */
    private boolean enabled;

    /** Path of the webhook endpoint. */
    private String path = "/webhooks/wompi";

    /**
     * Tells whether the endpoint is enabled.
     *
     * @return true if enabled
     */
    public boolean isEnabled() {
      return enabled;
    }

    /**
     * Enables or disables the endpoint.
     *
     * @param enabled true to expose it
     */
    public void setEnabled(boolean enabled) {
      this.enabled = enabled;
    }

    /**
     * Returns the endpoint path.
     *
     * @return the path, {@code /webhooks/wompi} by default
     */
    public String getPath() {
      return path;
    }

    /**
     * Sets the endpoint path.
     *
     * @param path the path
     */
    public void setPath(String path) {
      this.path = path;
    }
  }
}
