package io.github.cristianamad0.wompi;

import java.util.Map;
import java.util.Objects;

/**
 * The main fields of a Wompi transaction, as they come in an event or from {@code GET
 * /transactions/{id}}.
 *
 * @param id Wompi id of the transaction
 * @param reference the reference you sent to the checkout
 * @param status current status
 * @param rawStatus the status exactly as Wompi wrote it
 * @param amountInCents amount charged, in cents
 * @param currency currency code, for example {@code COP}
 * @param paymentMethodType payment method, for example {@code CARD}, {@code NEQUI} or {@code PSE};
 *     may be null
 * @param statusMessage message from the payment method; may be null
 */
public record WompiTransaction(
    String id,
    String reference,
    TransactionStatus status,
    String rawStatus,
    long amountInCents,
    String currency,
    String paymentMethodType,
    String statusMessage) {

  /**
   * Creates a transaction.
   *
   * @param id Wompi id of the transaction
   * @param reference the reference you sent to the checkout
   * @param status current status
   * @param rawStatus the status exactly as Wompi wrote it
   * @param amountInCents amount charged, in cents
   * @param currency currency code
   * @param paymentMethodType payment method; may be null
   * @param statusMessage message from the payment method; may be null
   */
  public WompiTransaction {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(status, "status");
  }

  /**
   * Tells whether the transaction was paid.
   *
   * @return true if the status is {@link TransactionStatus#APPROVED}
   */
  public boolean isApproved() {
    return status == TransactionStatus.APPROVED;
  }

  /** Reads the {@code transaction} object of an event or the {@code data} of a lookup. */
  static WompiTransaction from(Map<?, ?> json) {
    Object id = json.get("id");
    if (id == null) {
      throw new IllegalArgumentException("transaction has no id");
    }
    String rawStatus = text(json.get("status"));
    Object amount = json.get("amount_in_cents");
    return new WompiTransaction(
        Json.asText(id),
        text(json.get("reference")),
        TransactionStatus.of(rawStatus),
        rawStatus,
        amount instanceof Number ? ((Number) amount).longValue() : 0L,
        text(json.get("currency")),
        text(json.get("payment_method_type")),
        text(json.get("status_message")));
  }

  private static String text(Object value) {
    return value == null ? null : Json.asText(value);
  }
}
