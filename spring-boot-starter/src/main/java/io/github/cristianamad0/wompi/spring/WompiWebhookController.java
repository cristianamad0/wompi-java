package io.github.cristianamad0.wompi.spring;

import io.github.cristianamad0.wompi.InvalidEventException;
import io.github.cristianamad0.wompi.WompiEvent;
import io.github.cristianamad0.wompi.WompiEventVerifier;
import java.util.Objects;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Receives Wompi webhook events, verifies them and publishes each verified {@link WompiEvent} as a
 * Spring application event.
 *
 * <p>Listen to them anywhere in your application:
 *
 * <pre>{@code
 * @EventListener
 * void onWompiEvent(WompiEvent event) {
 *   event.transaction().filter(WompiTransaction::isApproved)
 *       .ifPresent(tx -> payments.markPaid(tx.reference(), tx.amountInCents()));
 * }
 * }</pre>
 *
 * <p>Answers 200 when the event is processed, 400 when it cannot be trusted. If a listener throws,
 * the answer is an error and Wompi will retry, so make listeners idempotent.
 */
@RestController
public class WompiWebhookController {

  private static final Log LOG = LogFactory.getLog(WompiWebhookController.class);

  private final WompiEventVerifier verifier;
  private final ApplicationEventPublisher publisher;

  /**
   * Creates the controller.
   *
   * @param verifier verifies the events
   * @param publisher publishes the verified events
   */
  public WompiWebhookController(WompiEventVerifier verifier, ApplicationEventPublisher publisher) {
    this.verifier = Objects.requireNonNull(verifier, "verifier");
    this.publisher = Objects.requireNonNull(publisher, "publisher");
  }

  /**
   * Handles a webhook call.
   *
   * @param body the raw request body
   * @param checksum the {@code X-Event-Checksum} header, if any
   * @return 200 if the event was verified and published, 400 if it cannot be trusted
   */
  @PostMapping("${wompi.webhook.path:/webhooks/wompi}")
  public ResponseEntity<Void> receive(
      @RequestBody String body,
      @RequestHeader(value = "X-Event-Checksum", required = false) String checksum) {
    WompiEvent event;
    try {
      event = verifier.verify(body, checksum);
    } catch (InvalidEventException e) {
      LOG.warn("Rejected Wompi event: " + e.getMessage());
      return ResponseEntity.badRequest().build();
    }
    publisher.publishEvent(event);
    return ResponseEntity.ok().build();
  }
}
