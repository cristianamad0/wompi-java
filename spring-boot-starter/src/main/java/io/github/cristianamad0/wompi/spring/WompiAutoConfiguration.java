package io.github.cristianamad0.wompi.spring;

import io.github.cristianamad0.wompi.WompiClient;
import io.github.cristianamad0.wompi.WompiEventVerifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.AnyNestedCondition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

/**
 * Spring Boot auto-configuration for wompi-java.
 *
 * <ul>
 *   <li>{@link WompiCheckoutFactory} when {@code wompi.public-key} and {@code
 *       wompi.integrity-secret} are set.
 *   <li>{@link WompiEventVerifier} when {@code wompi.events-secret} is set.
 *   <li>{@link WompiClient} when {@code wompi.public-key} or {@code wompi.environment} is set.
 *   <li>{@link WompiWebhookController} in servlet web applications when {@code
 *       wompi.webhook.enabled=true}.
 * </ul>
 *
 * <p>Every bean backs off if you define your own.
 */
@AutoConfiguration
@EnableConfigurationProperties(WompiProperties.class)
public class WompiAutoConfiguration {

  /** Creates the auto-configuration; Spring calls it. */
  public WompiAutoConfiguration() {}

  /**
   * Checkout links signed with the configured keys.
   *
   * @param properties the {@code wompi.*} settings
   * @return the factory
   */
  @Bean
  @ConditionalOnMissingBean
  @ConditionalOnProperty(prefix = "wompi", name = {"public-key", "integrity-secret"})
  public WompiCheckoutFactory wompiCheckoutFactory(WompiProperties properties) {
    return new WompiCheckoutFactory(properties.getPublicKey(), properties.getIntegritySecret());
  }

  /**
   * Event verifier with the configured events secret.
   *
   * @param properties the {@code wompi.*} settings
   * @return the verifier
   */
  @Bean
  @ConditionalOnMissingBean
  @ConditionalOnProperty(prefix = "wompi", name = "events-secret")
  public WompiEventVerifier wompiEventVerifier(WompiProperties properties) {
    return new WompiEventVerifier(properties.getEventsSecret());
  }

  /**
   * API client for the configured environment.
   *
   * @param properties the {@code wompi.*} settings
   * @return the client
   */
  @Bean
  @ConditionalOnMissingBean
  @Conditional(OnPublicKeyOrEnvironment.class)
  public WompiClient wompiClient(WompiProperties properties) {
    return new WompiClient(properties.resolvedEnvironment());
  }

  /**
   * The webhook endpoint, only in servlet web applications and when enabled. It needs a {@link
   * WompiEventVerifier}, so enabling it without {@code wompi.events-secret} (or your own verifier
   * bean) stops the application at startup with a clear error.
   */
  @Configuration(proxyBeanMethods = false)
  @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
  @ConditionalOnClass(name = "org.springframework.web.bind.annotation.RestController")
  @ConditionalOnProperty(prefix = "wompi.webhook", name = "enabled", havingValue = "true")
  static class WebhookConfiguration {

    @Bean
    @ConditionalOnMissingBean
    WompiWebhookController wompiWebhookController(
        WompiEventVerifier verifier, ApplicationEventPublisher publisher) {
      return new WompiWebhookController(verifier, publisher);
    }
  }

  /** Matches when {@code wompi.public-key} or {@code wompi.environment} is set. */
  static class OnPublicKeyOrEnvironment extends AnyNestedCondition {

    OnPublicKeyOrEnvironment() {
      super(ConfigurationPhase.REGISTER_BEAN);
    }

    @ConditionalOnProperty(prefix = "wompi", name = "public-key")
    static class PublicKey {}

    @ConditionalOnProperty(prefix = "wompi", name = "environment")
    static class Environment {}
  }
}
