package io.github.cristianamad0.wompi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Runs the client against a local fake of the Wompi API; no real network calls. */
class WompiClientTest {

  private static final String TRANSACTION =
      "{\"data\":{\"id\":\"15113-1\",\"reference\":\"order-7\",\"status\":\"DECLINED\","
          + "\"amount_in_cents\":1500000,\"currency\":\"COP\",\"payment_method_type\":\"CARD\","
          + "\"status_message\":\"Fondos insuficientes\"},\"meta\":{}}";

  private interface ServerTest {
    void run(WompiClient client) throws Exception;
  }

  private static void withServer(ServerTest test) throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext(
        "/v1/transactions/",
        exchange -> {
          String id = exchange.getRequestURI().getPath().substring("/v1/transactions/".length());
          int status;
          String body;
          switch (id) {
            case "15113-1":
              status = 200;
              body = TRANSACTION;
              break;
            case "boom":
              status = 500;
              body = "{\"error\":\"internal\"}";
              break;
            default:
              status = 404;
              body = "{\"error\":{\"type\":\"NOT_FOUND_ERROR\"}}";
          }
          byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(status, bytes.length);
          try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
          } catch (IOException ignored) {
            // the client closed the connection
          }
        });
    server.start();
    try {
      URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/");
      test.run(new WompiClient(base, HttpClient.newHttpClient(), Duration.ofSeconds(5)));
    } finally {
      server.stop(0);
    }
  }

  @Test
  void readsATransaction() throws Exception {
    withServer(
        client -> {
          WompiTransaction tx = client.getTransaction("15113-1").orElseThrow();
          assertEquals("order-7", tx.reference());
          assertEquals(TransactionStatus.DECLINED, tx.status());
          assertEquals(1_500_000L, tx.amountInCents());
          assertEquals("Fondos insuficientes", tx.statusMessage());
        });
  }

  @Test
  void unknownIdIsEmpty() throws Exception {
    withServer(client -> assertEquals(Optional.empty(), client.getTransaction("missing")));
  }

  @Test
  void serverErrorThrows() throws Exception {
    withServer(
        client -> {
          WompiApiException error =
              assertThrows(WompiApiException.class, () -> client.getTransaction("boom"));
          assertEquals(500, error.statusCode());
          assertTrue(error.responseBody().contains("internal"));
        });
  }
}
