package io.github.cristianamad0.wompi;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Reads transactions from the Wompi REST API with the JDK's own HTTP client.
 *
 * <p>Use it to confirm a payment when the customer comes back from the checkout, or as a backup if
 * an event did not arrive. Looking up a transaction by id needs no key.
 *
 * <pre>{@code
 * WompiClient client = new WompiClient(WompiEnvironment.SANDBOX);
 * Optional<WompiTransaction> tx = client.getTransaction(idFromRedirect);
 * }</pre>
 */
public final class WompiClient {

  private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(15);

  private final URI apiBaseUrl;
  private final HttpClient httpClient;
  private final Duration timeout;

  /**
   * Creates a client for an environment with a default HTTP client.
   *
   * @param environment {@link WompiEnvironment#SANDBOX} or {@link WompiEnvironment#PRODUCTION}
   */
  public WompiClient(WompiEnvironment environment) {
    this(
        Objects.requireNonNull(environment, "environment").apiBaseUrl(),
        HttpClient.newBuilder().connectTimeout(DEFAULT_TIMEOUT).build(),
        DEFAULT_TIMEOUT);
  }

  /**
   * Creates a client with your own base address, HTTP client and timeout.
   *
   * @param apiBaseUrl base address of the API, for example {@code https://sandbox.wompi.co/v1}
   * @param httpClient the HTTP client to use
   * @param timeout maximum time to wait for each response
   */
  public WompiClient(URI apiBaseUrl, HttpClient httpClient, Duration timeout) {
    this.apiBaseUrl = Objects.requireNonNull(apiBaseUrl, "apiBaseUrl");
    this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
    this.timeout = Objects.requireNonNull(timeout, "timeout");
  }

  /**
   * Looks up a transaction by its Wompi id ({@code GET /transactions/{id}}).
   *
   * @param transactionId the id Wompi gives you, for example in the redirect after paying
   * @return the transaction, or empty if Wompi does not know that id
   * @throws WompiApiException if Wompi answers with another error or cannot be reached
   */
  public Optional<WompiTransaction> getTransaction(String transactionId) {
    if (transactionId == null || transactionId.isBlank()) {
      throw new IllegalArgumentException("transactionId must not be empty");
    }
    URI uri = URI.create(trimSlash(apiBaseUrl.toString()) + "/transactions/" + encode(transactionId));
    HttpRequest request =
        HttpRequest.newBuilder(uri).timeout(timeout).header("Accept", "application/json").GET().build();
    HttpResponse<String> response;
    try {
      response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new WompiApiException("Could not reach the Wompi API", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new WompiApiException("Interrupted while calling the Wompi API", e);
    }
    if (response.statusCode() == 404) {
      return Optional.empty();
    }
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new WompiApiException(response.statusCode(), response.body());
    }
    Object parsed;
    try {
      parsed = Json.parse(response.body());
    } catch (IllegalArgumentException e) {
      throw new WompiApiException("Wompi API answered with invalid JSON", e);
    }
    if (!(parsed instanceof Map) || !(((Map<?, ?>) parsed).get("data") instanceof Map)) {
      return Optional.empty();
    }
    return Optional.of(WompiTransaction.from((Map<?, ?>) ((Map<?, ?>) parsed).get("data")));
  }

  private static String trimSlash(String url) {
    return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
  }

  private static String encode(String segment) {
    return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
  }
}
