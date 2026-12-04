package io.github.cristianamad0.wompi;

/** Base class of the errors this library throws. */
public class WompiException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param message a description of the problem
   */
  public WompiException(String message) {
    super(message);
  }

  /**
   * Creates the exception with a cause.
   *
   * @param message a description of the problem
   * @param cause the original error
   */
  public WompiException(String message, Throwable cause) {
    super(message, cause);
  }
}
