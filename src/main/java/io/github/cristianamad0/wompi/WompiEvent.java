package io.github.cristianamad0.wompi;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * An event sent by Wompi to your webhook, already verified by {@link WompiEventVerifier}.
 *
 * @param type the event type, for example {@code transaction.updated}
 * @param environment {@code test} or {@code prod}; may be null
 * @param timestamp the UNIX time of the event, as used in the checksum
 * @param sentAt when the event was first sent, as Wompi wrote it; may be null
 * @param data the {@code data} object of the event, as nested maps and lists
 */
public record WompiEvent(
    String type, String environment, long timestamp, String sentAt, Map<String, Object> data) {

  /** Event type sent when the status of a transaction changes. */
  public static final String TRANSACTION_UPDATED = "transaction.updated";

  /**
   * Creates an event.
   *
   * @param type the event type
   * @param environment {@code test} or {@code prod}; may be null
   * @param timestamp the UNIX time of the event
   * @param sentAt when the event was first sent; may be null
   * @param data the {@code data} object of the event
   */
  public WompiEvent {
    Objects.requireNonNull(type, "type");
    // JSON values may be null, which Map.copyOf does not accept.
    data = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(data, "data")));
  }

  /**
   * Tells whether this is a {@code transaction.updated} event.
   *
   * @return true if the type is {@link #TRANSACTION_UPDATED}
   */
  public boolean isTransactionUpdate() {
    return TRANSACTION_UPDATED.equals(type);
  }

  /**
   * Returns the transaction carried by the event, if there is one.
   *
   * @return the {@code data.transaction} object, read as a {@link WompiTransaction}
   */
  public Optional<WompiTransaction> transaction() {
    Object transaction = data.get("transaction");
    if (transaction instanceof Map) {
      return Optional.of(WompiTransaction.from((Map<?, ?>) transaction));
    }
    return Optional.empty();
  }
}
