package io.github.cristianamad0.wompi;

/** The status of a Wompi transaction. */
public enum TransactionStatus {

  /** Waiting for the result; it will change. */
  PENDING,

  /** Paid. */
  APPROVED,

  /** Rejected by the bank or the payment method. */
  DECLINED,

  /** Cancelled after being approved. */
  VOIDED,

  /** Failed because of an error. */
  ERROR,

  /** A status this version of the library does not know. */
  UNKNOWN;

  /**
   * Reads a status as Wompi writes it.
   *
   * @param value for example {@code APPROVED}; may be null
   * @return the status, or {@link #UNKNOWN}
   */
  public static TransactionStatus of(String value) {
    if (value == null) {
      return UNKNOWN;
    }
    for (TransactionStatus status : values()) {
      if (status != UNKNOWN && status.name().equals(value)) {
        return status;
      }
    }
    return UNKNOWN;
  }

  /**
   * Tells whether the status will not change any more.
   *
   * @return true for every status except {@link #PENDING} and {@link #UNKNOWN}
   */
  public boolean isFinal() {
    return this != PENDING && this != UNKNOWN;
  }
}
