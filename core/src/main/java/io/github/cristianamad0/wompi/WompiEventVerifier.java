package io.github.cristianamad0.wompi;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Checks that a webhook event really comes from Wompi and reads it.
 *
 * <p>For each name in {@code signature.properties} (for example {@code transaction.status}) it
 * takes that value from {@code data}, joins the values in order, adds the {@code timestamp} and
 * your events secret, and compares the SHA-256 with the checksum Wompi sent.
 *
 * <pre>{@code
 * WompiEventVerifier verifier = new WompiEventVerifier(System.getenv("WOMPI_EVENTS_SECRET"));
 *
 * // In your webhook, with the raw request body:
 * WompiEvent event = verifier.verify(body, request.getHeader("X-Event-Checksum"));
 * event.transaction().ifPresent(tx -> {
 *   if (tx.isApproved()) {
 *     markAsPaid(tx.reference(), tx.amountInCents());
 *   }
 * });
 * }</pre>
 *
 * <p>Verifying the checksum proves who sent the event, not that it is new: Wompi may send the same
 * event again, so make the work it triggers idempotent (for example, ignore a payment you already
 * recorded). Also check that the reference and amount match what you expected.
 */
public final class WompiEventVerifier {

  /** Longest piece of the request body repeated in an error message. */
  private static final int MAX_ECHO = 100;

  private final String eventsSecret;

  /**
   * Creates a verifier.
   *
   * @param eventsSecret your events secret from the Wompi dashboard ("Secretos para integración
   *     técnica")
   */
  public WompiEventVerifier(String eventsSecret) {
    if (eventsSecret == null || eventsSecret.isBlank()) {
      throw new IllegalArgumentException("eventsSecret must not be empty");
    }
    this.eventsSecret = eventsSecret;
  }

  /**
   * Verifies an event using the checksum inside its body.
   *
   * @param body the raw JSON body of the request
   * @return the verified event
   * @throws InvalidEventException if the event cannot be trusted
   */
  public WompiEvent verify(String body) {
    return verify(body, null);
  }

  /**
   * Verifies an event, preferring the checksum of the {@code X-Event-Checksum} header.
   *
   * @param body the raw JSON body of the request
   * @param checksumHeader value of the {@code X-Event-Checksum} header; if null or blank, the
   *     {@code signature.checksum} of the body is used
   * @return the verified event
   * @throws InvalidEventException if the event cannot be trusted
   */
  public WompiEvent verify(String body, String checksumHeader) {
    Map<?, ?> root = parseObject(body);
    Map<?, ?> data = object(root.get("data"), "data");
    Map<?, ?> signature = object(root.get("signature"), "signature");
    Object properties = signature.get("properties");
    if (!(properties instanceof List) || ((List<?>) properties).isEmpty()) {
      throw new InvalidEventException("signature.properties is missing or empty");
    }
    Object timestamp = root.get("timestamp");
    if (!(timestamp instanceof Long)) {
      throw new InvalidEventException("timestamp is missing or not a whole number");
    }

    StringBuilder joined = new StringBuilder();
    for (Object property : (List<?>) properties) {
      if (!(property instanceof String)) {
        throw new InvalidEventException("signature.properties must contain strings");
      }
      joined.append(Json.asText(valueAt(data, (String) property)));
    }

    String received =
        checksumHeader != null && !checksumHeader.isBlank()
            ? checksumHeader.trim()
            : asString(signature.get("checksum"));
    String expected =
        WompiSignatures.eventChecksum(joined.toString(), (Long) timestamp, eventsSecret);
    if (!WompiSignatures.matches(expected, received)) {
      throw new InvalidEventException("Event checksum does not match");
    }

    Object type = root.get("event");
    if (!(type instanceof String)) {
      throw new InvalidEventException("event type is missing");
    }
    @SuppressWarnings("unchecked")
    Map<String, Object> dataMap = (Map<String, Object>) data;
    return new WompiEvent(
        (String) type,
        asString(root.get("environment")),
        (Long) timestamp,
        asString(root.get("sent_at")),
        dataMap);
  }

  /**
   * Tells whether an event can be trusted, without throwing.
   *
   * @param body the raw JSON body of the request
   * @param checksumHeader value of the {@code X-Event-Checksum} header; may be null
   * @return true if {@link #verify(String, String)} would succeed
   */
  public boolean isValid(String body, String checksumHeader) {
    try {
      verify(body, checksumHeader);
      return true;
    } catch (InvalidEventException e) {
      return false;
    }
  }

  private static Map<?, ?> parseObject(String body) {
    Objects.requireNonNull(body, "body");
    Object parsed;
    try {
      parsed = Json.parse(body);
    } catch (IllegalArgumentException e) {
      throw new InvalidEventException("Event body is not valid JSON", e);
    }
    return object(parsed, "event body");
  }

  private static Map<?, ?> object(Object value, String name) {
    if (!(value instanceof Map)) {
      throw new InvalidEventException(name + " is missing or not an object");
    }
    return (Map<?, ?>) value;
  }

  private static Object valueAt(Map<?, ?> data, String path) {
    Object current = data;
    for (String part : path.split("\\.", -1)) {
      if (!(current instanceof Map)) {
        throw new InvalidEventException("Signed property not found: " + printable(path));
      }
      Map<?, ?> map = (Map<?, ?>) current;
      if (!map.containsKey(part)) {
        throw new InvalidEventException("Signed property not found: " + printable(path));
      }
      current = map.get(part);
    }
    if (current == null || current instanceof Map || current instanceof List) {
      throw new InvalidEventException("Signed property is not a simple value: " + printable(path));
    }
    return current;
  }

  /**
   * Makes text that came from the request body safe to put in an exception message, which callers
   * often log: control characters such as line breaks become "?", so a crafted event cannot forge
   * log lines, and long text is cut.
   */
  private static String printable(String text) {
    String clean = text.replaceAll("\\p{Cntrl}", "?");
    return clean.length() > MAX_ECHO ? clean.substring(0, MAX_ECHO) + "..." : clean;
  }

  private static String asString(Object value) {
    return value instanceof String ? (String) value : null;
  }
}
