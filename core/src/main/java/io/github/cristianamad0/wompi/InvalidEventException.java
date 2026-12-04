package io.github.cristianamad0.wompi;

/**
 * Thrown when an event cannot be trusted: it is not valid JSON, a signed field is missing, or its
 * checksum does not match. Ignore such events; a webhook may still answer 200 so Wompi does not
 * retry them.
 */
public class InvalidEventException extends WompiException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message a description of the problem
   */
  public InvalidEventException(String message) {
    super(message);
  }

  /**
   * Creates the exception with a cause.
   *
   * @param message a description of the problem
   * @param cause the original error
   */
  public InvalidEventException(String message, Throwable cause) {
    super(message, cause);
  }
}
