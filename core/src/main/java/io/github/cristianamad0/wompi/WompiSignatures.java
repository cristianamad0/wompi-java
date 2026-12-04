package io.github.cristianamad0.wompi;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;

/**
 * The SHA-256 signatures Wompi uses.
 *
 * <p>Compute them on your server: they need your secrets, which must never reach a browser or an
 * app.
 */
public final class WompiSignatures {

  private static final DateTimeFormatter EXPIRATION_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT)
          .withZone(ZoneOffset.UTC);

  private WompiSignatures() {}

  /**
   * Integrity signature for the Web Checkout or the Widget: SHA-256 of reference + amount in cents
   * + currency + integrity secret.
   *
   * <p>It stops a customer from changing the amount or the reference in the browser.
   *
   * @param reference unique payment reference
   * @param amountInCents amount in cents (COP 24,900 is {@code 2490000})
   * @param currency currency code, for example {@code COP}
   * @param integritySecret your integrity secret from the Wompi dashboard
   * @return the signature in lowercase hexadecimal
   */
  public static String integrity(
      String reference, long amountInCents, String currency, String integritySecret) {
    return sha256(
        require(reference, "reference")
            + amountInCents
            + require(currency, "currency")
            + require(integritySecret, "integritySecret"));
  }

  /**
   * Integrity signature for a payment link that expires: the expiration time goes between the
   * currency and the secret.
   *
   * @param reference unique payment reference
   * @param amountInCents amount in cents
   * @param currency currency code, for example {@code COP}
   * @param expirationTime when the payment stops being accepted
   * @param integritySecret your integrity secret from the Wompi dashboard
   * @return the signature in lowercase hexadecimal
   * @see #formatExpirationTime(Instant)
   */
  public static String integrity(
      String reference,
      long amountInCents,
      String currency,
      Instant expirationTime,
      String integritySecret) {
    Objects.requireNonNull(expirationTime, "expirationTime");
    return sha256(
        require(reference, "reference")
            + amountInCents
            + require(currency, "currency")
            + formatExpirationTime(expirationTime)
            + require(integritySecret, "integritySecret"));
  }

  /**
   * Formats an expiration time the way Wompi expects it, in UTC with milliseconds, for example
   * {@code 2026-06-09T20:28:50.000Z}. The same text must be signed and sent.
   *
   * @param expirationTime the instant to format
   * @return the formatted text
   */
  public static String formatExpirationTime(Instant expirationTime) {
    return EXPIRATION_FORMAT.format(Objects.requireNonNull(expirationTime, "expirationTime"));
  }

  /**
   * Checksum of an event: SHA-256 of the values listed in {@code signature.properties} (already
   * joined, in order) + the event {@code timestamp} + your events secret.
   *
   * <p>Most applications should use {@link WompiEventVerifier}, which reads the event and does this
   * for you.
   *
   * @param joinedValues the property values joined in order, with no separator
   * @param timestamp the {@code timestamp} field of the event
   * @param eventsSecret your events secret from the Wompi dashboard
   * @return the checksum in lowercase hexadecimal
   */
  public static String eventChecksum(String joinedValues, long timestamp, String eventsSecret) {
    return sha256(require(joinedValues, "joinedValues") + timestamp + require(eventsSecret, "eventsSecret"));
  }

  /**
   * Compares two hexadecimal signatures in constant time, ignoring letter case.
   *
   * @param expected the signature you computed
   * @param received the signature you received; may be null
   * @return true if both are equal
   */
  public static boolean matches(String expected, String received) {
    if (expected == null || received == null) {
      return false;
    }
    return MessageDigest.isEqual(
        expected.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8),
        received.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
  }

  static String sha256(String text) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is not available", e);
    }
  }

  private static String require(String value, String name) {
    if (value == null || value.isEmpty()) {
      throw new IllegalArgumentException(name + " must not be empty");
    }
    return value;
  }
}
