package io.github.cristianamad0.wompi;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Builds a signed link to Wompi's Web Checkout.
 *
 * <p>Build it on your server, because it needs the integrity secret, and send the customer to the
 * resulting address.
 *
 * <pre>{@code
 * URI link = WompiCheckout.builder(publicKey, integritySecret)
 *     .reference("order-1042")
 *     .amountInCents(2_490_000)
 *     .redirectUrl("https://example.com/payment/result")
 *     .customerEmail("customer@example.com")
 *     .build()
 *     .uri();
 * }</pre>
 */
public final class WompiCheckout {

  /** Address of Wompi's Web Checkout. */
  public static final URI DEFAULT_CHECKOUT_URL = URI.create("https://checkout.wompi.co/p/");

  private final URI uri;
  private final String integritySignature;
  private final Map<String, String> parameters;

  private WompiCheckout(URI uri, String integritySignature, Map<String, String> parameters) {
    this.uri = uri;
    this.integritySignature = integritySignature;
    this.parameters = parameters;
  }

  /**
   * Starts a checkout link.
   *
   * @param publicKey your public key ({@code pub_test_...} or {@code pub_prod_...})
   * @param integritySecret your integrity secret; it is used for the signature and is not put in
   *     the link
   * @return a new builder with currency {@code COP}
   */
  public static Builder builder(String publicKey, String integritySecret) {
    return new Builder(publicKey, integritySecret);
  }

  /**
   * Returns the full checkout address to send the customer to.
   *
   * @return the signed address
   */
  public URI uri() {
    return uri;
  }

  /**
   * Returns the integrity signature, for example to use with the Widget instead of the link.
   *
   * @return the signature in lowercase hexadecimal
   */
  public String integritySignature() {
    return integritySignature;
  }

  /**
   * Returns the query parameters of the link, in order and not encoded.
   *
   * @return parameter names and values
   */
  public Map<String, String> parameters() {
    return parameters;
  }

  /** Builder for {@link WompiCheckout}. */
  public static final class Builder {

    private final String publicKey;
    private final String integritySecret;
    private URI checkoutUrl = DEFAULT_CHECKOUT_URL;
    private String reference;
    private long amountInCents;
    private String currency = "COP";
    private Instant expirationTime;
    private final Map<String, String> optional = new LinkedHashMap<>();

    private Builder(String publicKey, String integritySecret) {
      if (publicKey == null || publicKey.isBlank()) {
        throw new IllegalArgumentException("publicKey must not be empty");
      }
      if (integritySecret == null || integritySecret.isBlank()) {
        throw new IllegalArgumentException("integritySecret must not be empty");
      }
      this.publicKey = publicKey;
      this.integritySecret = integritySecret;
    }

    /**
     * Sets the unique reference of the payment. Required.
     *
     * @param reference your own id for this payment; do not reuse it
     * @return this builder
     */
    public Builder reference(String reference) {
      this.reference = reference;
      return this;
    }

    /**
     * Sets the amount in cents. Required.
     *
     * @param amountInCents for example {@code 2_490_000} for COP 24,900; must be positive
     * @return this builder
     */
    public Builder amountInCents(long amountInCents) {
      this.amountInCents = amountInCents;
      return this;
    }

    /**
     * Sets the currency. Defaults to {@code COP}.
     *
     * @param currency currency code
     * @return this builder
     */
    public Builder currency(String currency) {
      this.currency = currency;
      return this;
    }

    /**
     * Sets when the payment stops being accepted. It becomes part of the signature.
     *
     * @param expirationTime the expiration instant
     * @return this builder
     */
    public Builder expirationTime(Instant expirationTime) {
      this.expirationTime = expirationTime;
      return this;
    }

    /**
     * Sets where Wompi sends the customer after paying. Wompi adds the transaction id to it.
     *
     * @param redirectUrl an absolute address of your site
     * @return this builder
     */
    public Builder redirectUrl(String redirectUrl) {
      return set("redirect-url", redirectUrl);
    }

    /**
     * Pre-fills the customer's email.
     *
     * @param email the email
     * @return this builder
     */
    public Builder customerEmail(String email) {
      return set("customer-data:email", email);
    }

    /**
     * Pre-fills the customer's full name.
     *
     * @param fullName the name
     * @return this builder
     */
    public Builder customerFullName(String fullName) {
      return set("customer-data:full-name", fullName);
    }

    /**
     * Pre-fills the customer's phone number.
     *
     * @param prefix country prefix, for example {@code +57}; may be null
     * @param number the phone number
     * @return this builder
     */
    public Builder customerPhoneNumber(String prefix, String number) {
      set("customer-data:phone-number-prefix", prefix);
      return set("customer-data:phone-number", number);
    }

    /**
     * Pre-fills the customer's identity document.
     *
     * @param type document type, for example {@code CC} or {@code NIT}
     * @param number the document number
     * @return this builder
     */
    public Builder customerLegalId(String type, String number) {
      set("customer-data:legal-id-type", type);
      return set("customer-data:legal-id", number);
    }

    /**
     * Sets the VAT included in the amount.
     *
     * @param vatInCents VAT in cents; it is part of the total, not added to it
     * @return this builder
     */
    public Builder vatInCents(long vatInCents) {
      return set("tax-in-cents:vat", Long.toString(vatInCents));
    }

    /**
     * Sets the consumption tax included in the amount.
     *
     * @param consumptionInCents consumption tax in cents; it is part of the total
     * @return this builder
     */
    public Builder consumptionTaxInCents(long consumptionInCents) {
      return set("tax-in-cents:consumption", Long.toString(consumptionInCents));
    }

    /**
     * Adds any other checkout parameter, for example {@code shipping-address:city}.
     *
     * @param name parameter name as Wompi documents it
     * @param value parameter value; null removes it
     * @return this builder
     */
    public Builder parameter(String name, String value) {
      Objects.requireNonNull(name, "name");
      switch (name) {
        case "public-key":
        case "currency":
        case "amount-in-cents":
        case "reference":
        case "signature:integrity":
        case "expiration-time":
          throw new IllegalArgumentException(name + " is set by the builder");
        default:
          return set(name, value);
      }
    }

    /**
     * Changes the checkout address, for example to test against a mock server.
     *
     * @param checkoutUrl the checkout address
     * @return this builder
     */
    public Builder checkoutUrl(URI checkoutUrl) {
      this.checkoutUrl = Objects.requireNonNull(checkoutUrl, "checkoutUrl");
      return this;
    }

    /**
     * Signs the payment and builds the link.
     *
     * @return the checkout link
     * @throws IllegalStateException if the reference or amount are missing
     */
    public WompiCheckout build() {
      if (reference == null || reference.isBlank()) {
        throw new IllegalStateException("reference is required");
      }
      if (amountInCents <= 0) {
        throw new IllegalStateException("amountInCents must be positive");
      }
      if (currency == null || currency.isBlank()) {
        throw new IllegalStateException("currency is required");
      }
      String signature =
          expirationTime == null
              ? WompiSignatures.integrity(reference, amountInCents, currency, integritySecret)
              : WompiSignatures.integrity(
                  reference, amountInCents, currency, expirationTime, integritySecret);

      Map<String, String> params = new LinkedHashMap<>();
      params.put("public-key", publicKey);
      params.put("currency", currency);
      params.put("amount-in-cents", Long.toString(amountInCents));
      params.put("reference", reference);
      params.put("signature:integrity", signature);
      if (expirationTime != null) {
        params.put("expiration-time", WompiSignatures.formatExpirationTime(expirationTime));
      }
      params.putAll(optional);

      StringBuilder query = new StringBuilder();
      for (Map.Entry<String, String> entry : params.entrySet()) {
        query.append(query.length() == 0 ? '?' : '&');
        query.append(entry.getKey()).append('=').append(encode(entry.getValue()));
      }
      URI uri = URI.create(checkoutUrl.toString() + query);
      return new WompiCheckout(uri, signature, java.util.Collections.unmodifiableMap(params));
    }

    private Builder set(String name, String value) {
      if (value == null) {
        optional.remove(name);
      } else {
        optional.put(name, value);
      }
      return this;
    }

    private static String encode(String value) {
      return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
  }
}
