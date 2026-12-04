package io.github.cristianamad0.wompi.spring;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.cristianamad0.wompi.WompiClient;
import io.github.cristianamad0.wompi.WompiEvent;
import io.github.cristianamad0.wompi.WompiEventVerifier;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class WompiAutoConfigurationTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(WompiAutoConfiguration.class));

  private final WebApplicationContextRunner webRunner =
      new WebApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(WompiAutoConfiguration.class));

  @Test
  void nothingWithoutProperties() {
    runner.run(
        context -> {
          assertThat(context).doesNotHaveBean(WompiCheckoutFactory.class);
          assertThat(context).doesNotHaveBean(WompiEventVerifier.class);
          assertThat(context).doesNotHaveBean(WompiClient.class);
        });
  }

  @Test
  void beansFromProperties() {
    runner
        .withPropertyValues(
            "wompi.public-key=pub_test_abc",
            "wompi.integrity-secret=test_integrity_abc",
            "wompi.events-secret=test_events_abc")
        .run(
            context -> {
              assertThat(context).hasSingleBean(WompiCheckoutFactory.class);
              assertThat(context).hasSingleBean(WompiEventVerifier.class);
              assertThat(context).hasSingleBean(WompiClient.class);
              String signature =
                  context
                      .getBean(WompiCheckoutFactory.class)
                      .newCheckout()
                      .reference("sk8-438k4-xmxm392-sn2m")
                      .amountInCents(2_490_000)
                      .build()
                      .integritySignature();
              assertThat(signature)
                  .isEqualTo("f7ba75ceee70d3435296da2f15fc0f95c00dd2b6f0f94da933c6bc0e00596ccd");
            });
  }

  @Test
  void clientFromExplicitEnvironment() {
    runner
        .withPropertyValues("wompi.environment=PRODUCTION")
        .run(context -> assertThat(context).hasSingleBean(WompiClient.class));
  }

  @Test
  void userBeansWin() {
    runner
        .withPropertyValues("wompi.events-secret=test_events_abc")
        .withBean(WompiEventVerifier.class, () -> new WompiEventVerifier("mine"))
        .run(context -> assertThat(context).hasSingleBean(WompiEventVerifier.class));
  }

  @Test
  void webhookOnlyWhenEnabledInAWebApp() {
    webRunner
        .withPropertyValues("wompi.events-secret=test_events_abc")
        .run(context -> assertThat(context).doesNotHaveBean(WompiWebhookController.class));
    webRunner
        .withPropertyValues("wompi.events-secret=test_events_abc", "wompi.webhook.enabled=true")
        .run(context -> assertThat(context).hasSingleBean(WompiWebhookController.class));
    runner
        .withPropertyValues("wompi.events-secret=test_events_abc", "wompi.webhook.enabled=true")
        .run(context -> assertThat(context).doesNotHaveBean(WompiWebhookController.class));
  }

  @Test
  void webhookPublishesVerifiedEventsAndRejectsOthers() {
    List<Object> published = new ArrayList<>();
    ApplicationEventPublisher publisher = published::add;
    WompiWebhookController controller =
        new WompiWebhookController(new WompiEventVerifier("test_events_abc"), publisher);
    String body =
        "{\"event\":\"transaction.updated\",\"data\":{\"transaction\":{\"id\":\"1234-1610641025-49201\","
            + "\"status\":\"APPROVED\",\"amount_in_cents\":4490000,\"reference\":\"order-1\","
            + "\"currency\":\"COP\"}},\"signature\":{\"properties\":[\"transaction.id\","
            + "\"transaction.status\",\"transaction.amount_in_cents\"],\"checksum\":"
            + "\"babb67fc7c38dedef75a4356e8f12bdf6c4a7bc971e599be0b5b2f335564a80c\"},"
            + "\"timestamp\":1530291411}";

    assertThat(controller.receive(body, null).getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(published).hasSize(1);
    assertThat(((WompiEvent) published.get(0)).transaction()).isPresent();

    String tampered = body.replace("APPROVED", "DECLINED");
    assertThat(controller.receive(tampered, null).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(published).hasSize(1);
  }
}
