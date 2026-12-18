# wompi-java

[![CI](https://github.com/cristianamad0/wompi-java/actions/workflows/ci.yml/badge.svg)](https://github.com/cristianamad0/wompi-java/actions/workflows/ci.yml) [![Maven Central: wompi-java](https://img.shields.io/maven-central/v/io.github.cristianamad0/wompi-java?label=wompi-java)](https://central.sonatype.com/artifact/io.github.cristianamad0/wompi-java) [![Maven Central: wompi-spring-boot-starter](https://img.shields.io/maven-central/v/io.github.cristianamad0/wompi-spring-boot-starter?label=wompi-spring-boot-starter)](https://central.sonatype.com/artifact/io.github.cristianamad0/wompi-spring-boot-starter) [![Javadoc: wompi-java](https://www.javadoc.io/badge/io.github.cristianamad0/wompi-java.svg)](https://www.javadoc.io/doc/io.github.cristianamad0/wompi-java)

[Español](README.md) · English

Tools to take payments with **Wompi Colombia** from Java 17+, with **no dependencies** (no Spring, no Jackson, no OkHttp): they work the same in Spring Boot 3 or 4, Quarkus, Micronaut or plain Java.

- **Signed Web Checkout links** with the integrity signature, including the variant with an expiration time.
- **Webhook event verification**: checks the SHA-256 checksum with your events secret and hands you the transaction already parsed.
- **Transaction lookup** by id with the JDK's own HTTP client.
- The **signatures** on their own, in case you use the Widget or another integration.

> **Unofficial** library: it is not made, endorsed or supported by Wompi. Always check the [official documentation](https://docs.wompi.co).

## Installation

```xml
<dependency>
  <groupId>io.github.cristianamad0</groupId>
  <artifactId>wompi-java</artifactId>
  <version>0.1.1</version>
</dependency>
```

Gradle: `implementation("io.github.cristianamad0:wompi-java:0.1.1")`

## Usage

Keys and secrets come from the Wompi dashboard and belong in environment variables, never in the code or in the frontend.

### 1. Send the customer to pay

```java
URI link = WompiCheckout.builder(System.getenv("WOMPI_PUBLIC_KEY"), System.getenv("WOMPI_INTEGRITY_SECRET"))
    .reference("order-1042")                  // unique per payment
    .amountInCents(2_490_000)                 // COP 24,900
    .redirectUrl("https://your-site.com/payment/result")
    .customerEmail("customer@example.com")
    .expirationTime(Instant.now().plus(Duration.ofMinutes(15)))   // optional
    .build()
    .uri();
// Redirect the customer to `link`.
```

### 2. Receive the webhook event

```java
WompiEventVerifier verifier = new WompiEventVerifier(System.getenv("WOMPI_EVENTS_SECRET"));

@PostMapping("/webhooks/wompi")
ResponseEntity<Void> event(@RequestBody String body,
                           @RequestHeader(value = "X-Event-Checksum", required = false) String checksum) {
  WompiEvent event;
  try {
    event = verifier.verify(body, checksum);
  } catch (InvalidEventException e) {
    return ResponseEntity.ok().build();       // not from Wompi, or tampered with: ignore it
  }
  event.transaction().ifPresent(tx -> {
    if (tx.isApproved()) {
      payments.markPaid(tx.reference(), tx.amountInCents());   // make it idempotent
    }
  });
  return ResponseEntity.ok().build();         // Wompi retries if it does not get a 200
}
```

Receive the body **as text** (`String`), without converting it to an object first, so you verify exactly what Wompi sent.

### 3. Look up a transaction

Useful when the customer comes back from the checkout (Wompi adds the transaction `id` to your `redirect-url`) or when an event did not arrive.

```java
WompiClient client = new WompiClient(WompiEnvironment.fromKey(System.getenv("WOMPI_PUBLIC_KEY")));
Optional<WompiTransaction> tx = client.getTransaction(transactionId);
```

## Spring Boot

With the starter, configuration and the webhook are ready through properties:

```xml
<dependency>
  <groupId>io.github.cristianamad0</groupId>
  <artifactId>wompi-spring-boot-starter</artifactId>
  <version>0.1.1</version>
</dependency>
```

```properties
wompi.public-key=${WOMPI_PUBLIC_KEY}
wompi.integrity-secret=${WOMPI_INTEGRITY_SECRET}
wompi.events-secret=${WOMPI_EVENTS_SECRET}
wompi.webhook.enabled=true            # exposes POST /webhooks/wompi
# wompi.webhook.path=/payments/wompi  # optional
# wompi.environment=SANDBOX           # optional; otherwise taken from the key prefix
```

```java
@Service
class Payments {
  private final WompiCheckoutFactory checkouts;   // injected for you

  URI pay(Order o) {
    return checkouts.newCheckout().reference(o.id()).amountInCents(o.totalInCents()).build().uri();
  }

  @EventListener                                   // only verified events arrive
  void onPayment(WompiEvent event) {
    event.transaction().filter(WompiTransaction::isApproved)
        .ifPresent(tx -> markPaid(tx.reference(), tx.amountInCents()));
  }
}
```

The endpoint answers 200 when the event is processed and 400 when it cannot be trusted. If your listener throws, Wompi retries. The beans (`WompiCheckoutFactory`, `WompiEventVerifier`, `WompiClient`) are created only when their properties are present, and you can replace any of them with your own.

## Good practices

- Compute signatures **on the server only**.
- Before marking something as paid, compare the transaction's reference and amount with what you expected.
- The same event can arrive more than once: recording a payment twice must have no effect.
- Try Sandbox first (keys `pub_test_` / `prv_test_`).

## Credits

Based on the Wompi integration that **Cristian Santiago Silva Muñoz** wrote for a booking system, rewritten as a general-purpose library by Cristian Amado.

## What is tested

Only what a test or the build checks:

- A correctly signed event is accepted; changing the status, the amount, the timestamp, one character of the checksum or the secret makes it fail (`PropiedadesTest`, 5,000 random events, checksum computed separately in the test).
- The integrity signature is the SHA-256 of reference, amount, currency and secret, as documented by Wompi (5,000 random cases).
- A damaged or made-up body never breaks verification: `isValid` only answers true or false and `verify` only throws `InvalidEventException` (20,000 bodies: random text, valid events with random edits, and JSON nested up to 5,000 levels).
- CI builds and runs every test on Java 17 and 21, and JaCoCo fails the build if line or branch coverage of `core` or `spring-boot-starter` drops below the floor set in its `pom.xml`.

Not covered: CI never calls the real Wompi API; transaction lookups are tested against a local server that imitates it.

## Security

[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/cristianamad0/wompi-java/badge)](https://scorecard.dev/viewer/?uri=github.com/cristianamad0/wompi-java)

Every week and on every change to `main`, [OpenSSF Scorecard](https://scorecard.dev) reviews the repository's security practices: workflow permissions, pinned actions, up-to-date dependencies and the security policy, among others. The details are in GitHub's *Security* tab.

To report a security problem, read [SECURITY.md](SECURITY.md) (in Spanish): use GitHub's private vulnerability reporting, not a public issue.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) (in Spanish; issues and pull requests in English are welcome too). Ideas: payment links (`/payment_links`), transaction lookup by reference with the private key, Nequi events, Spring WebFlux support.

The repository has two modules: `core` (artifact `wompi-java`, no dependencies) and `spring-boot-starter` (artifact `wompi-spring-boot-starter`).

## License

[MIT](LICENSE)
