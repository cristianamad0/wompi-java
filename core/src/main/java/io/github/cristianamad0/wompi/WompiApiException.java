package io.github.cristianamad0.wompi;

/** Thrown when the Wompi API answers with an unexpected HTTP status or cannot be reached. */
public class WompiApiException extends WompiException {

  private static final long serialVersionUID = 1L;

  /** HTTP status of the response, or -1 if there was no response. */
  private final int statusCode;

  /** Body of the response; may be null. */
  private final String responseBody;

  /**
   * Creates the exception for an HTTP response.
   *
   * @param statusCode HTTP status of the response
   * @param responseBody body of the response; may be null
   */
  public WompiApiException(int statusCode, String responseBody) {
    super("Wompi API answered HTTP " + statusCode);
    this.statusCode = statusCode;
    this.responseBody = responseBody;
  }

  /**
   * Creates the exception for a request that got no response.
   *
   * @param message a description of the problem
   * @param cause the original error
   */
  public WompiApiException(String message, Throwable cause) {
    super(message, cause);
    this.statusCode = -1;
    this.responseBody = null;
  }

  /**
   * Returns the HTTP status of the response.
   *
   * @return the status, or -1 if there was no response
   */
  public int statusCode() {
    return statusCode;
  }

  /**
   * Returns the body of the response, useful for logs.
   *
   * @return the body; may be null
   */
  public String responseBody() {
    return responseBody;
  }
}
