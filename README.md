# wompi-java

[![CI](https://github.com/cristianamad0/wompi-java/actions/workflows/ci.yml/badge.svg)](https://github.com/cristianamad0/wompi-java/actions/workflows/ci.yml) [![Maven Central: wompi-java](https://img.shields.io/maven-central/v/io.github.cristianamad0/wompi-java?label=wompi-java)](https://central.sonatype.com/artifact/io.github.cristianamad0/wompi-java) [![Maven Central: wompi-spring-boot-starter](https://img.shields.io/maven-central/v/io.github.cristianamad0/wompi-spring-boot-starter?label=wompi-spring-boot-starter)](https://central.sonatype.com/artifact/io.github.cristianamad0/wompi-spring-boot-starter) [![Javadoc: wompi-java](https://www.javadoc.io/badge/io.github.cristianamad0/wompi-java.svg)](https://www.javadoc.io/doc/io.github.cristianamad0/wompi-java) [![OpenSSF Best Practices](https://www.bestpractices.dev/projects/18327/badge)](https://www.bestpractices.dev/projects/18327)

Español · [English](README.en.md)

Herramientas para integrar pagos de **Wompi Colombia** desde Java 17+, **sin dependencias** (ni Spring, ni Jackson, ni OkHttp): funciona igual en Spring Boot 3 o 4, Quarkus, Micronaut o Java puro.

- **Links de Web Checkout firmados** con la firma de integridad (incluida la variante con fecha de expiración).
- **Verificación de eventos del webhook**: valida el checksum SHA-256 con tu secreto de eventos y te entrega la transacción ya leída.
- **Consulta de transacciones** por id con el cliente HTTP del propio JDK.
- Las **firmas** sueltas, por si usas el Widget u otra integración.

> Librería **no oficial**: no está hecha, respaldada ni soportada por Wompi. Revisa siempre la [documentación oficial](https://docs.wompi.co).

## Instalación

```xml
<dependency>
  <groupId>io.github.cristianamad0</groupId>
  <artifactId>wompi-java</artifactId>
  <version>0.1.1</version>
</dependency>
```

Gradle: `implementation("io.github.cristianamad0:wompi-java:0.1.1")`

## Uso

Las llaves y secretos salen del dashboard de Wompi y van en variables de entorno, nunca en el código ni en el frontend.

### 1. Mandar al cliente a pagar

```java
URI link = WompiCheckout.builder(System.getenv("WOMPI_PUBLIC_KEY"), System.getenv("WOMPI_INTEGRITY_SECRET"))
    .reference("pedido-1042")                 // única por pago
    .amountInCents(2_490_000)                 // $ 24.900 COP
    .redirectUrl("https://tu-sitio.com/pago/resultado")
    .customerEmail("cliente@correo.com")
    .expirationTime(Instant.now().plus(Duration.ofMinutes(15)))   // opcional
    .build()
    .uri();
// Redirige al cliente a `link`.
```

### 2. Recibir el evento del webhook

```java
WompiEventVerifier verificador = new WompiEventVerifier(System.getenv("WOMPI_EVENTS_SECRET"));

@PostMapping("/webhooks/wompi")
ResponseEntity<Void> evento(@RequestBody String cuerpo,
                            @RequestHeader(value = "X-Event-Checksum", required = false) String checksum) {
  WompiEvent evento;
  try {
    evento = verificador.verify(cuerpo, checksum);
  } catch (InvalidEventException e) {
    return ResponseEntity.ok().build();       // no es de Wompi o fue alterado: ignorarlo
  }
  evento.transaction().ifPresent(tx -> {
    if (tx.isApproved()) {
      pagos.marcarPagado(tx.reference(), tx.amountInCents());   // hazlo idempotente
    }
  });
  return ResponseEntity.ok().build();         // Wompi reintenta si no recibe 200
}
```

Recibe el cuerpo **como texto** (`String`), sin convertirlo antes a un objeto, para verificar exactamente lo que envió Wompi.

### 3. Consultar una transacción

Útil cuando el cliente vuelve del checkout (Wompi agrega el `id` de la transacción a tu `redirect-url`) o si un evento no llegó.

```java
WompiClient cliente = new WompiClient(WompiEnvironment.fromKey(System.getenv("WOMPI_PUBLIC_KEY")));
Optional<WompiTransaction> tx = cliente.getTransaction(idTransaccion);
```

## Spring Boot

Con el starter, la configuración y el webhook quedan listos con propiedades:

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
wompi.webhook.enabled=true            # expone POST /webhooks/wompi
# wompi.webhook.path=/pagos/wompi     # opcional
# wompi.environment=SANDBOX           # opcional; si no, se toma del prefijo de la llave
```

```java
@Service
class Pagos {
  private final WompiCheckoutFactory checkouts;   // se inyecta solo

  URI pagar(Pedido p) {
    return checkouts.newCheckout().reference(p.id()).amountInCents(p.totalEnCentavos()).build().uri();
  }

  @EventListener                                   // solo llegan eventos verificados
  void alPagar(WompiEvent evento) {
    evento.transaction().filter(WompiTransaction::isApproved)
        .ifPresent(tx -> marcarPagado(tx.reference(), tx.amountInCents()));
  }
}
```

El endpoint responde 200 cuando el evento queda procesado y 400 cuando no es confiable. Si tu listener lanza una excepción, Wompi reintenta. Los beans (`WompiCheckoutFactory`, `WompiEventVerifier`, `WompiClient`) se crean solo si están sus propiedades, y puedes reemplazar cualquiera con el tuyo.

## Buenas prácticas

- Calcula las firmas **solo en el servidor**.
- Antes de dar algo por pagado, compara la referencia y el monto de la transacción con lo que esperabas.
- Un mismo evento puede llegar más de una vez: que registrar un pago dos veces no tenga efecto.
- Prueba primero en Sandbox (llaves `pub_test_` / `prv_test_`).

## Créditos

Basada en la integración con Wompi que escribió **Cristian Santiago Silva Muñoz** para un sistema de reservas, reescrita como librería genérica por Cristian Amado.

## Promesas y cómo se comprueban

Solo aparece aquí lo que una prueba o el build revisa. Las pruebas de propiedades generan miles de casos al azar con una semilla fija, así que si una falla, el mensaje trae el caso y se repite igual.

| Promesa | Cómo se comprueba |
| --- | --- |
| Un evento bien firmado se acepta; cambiar el estado, el monto, la marca de tiempo, un carácter del checksum o el secreto hace que se rechace | `PropiedadesTest`, en 5.000 eventos al azar, con el checksum calculado aparte en la prueba. |
| La firma de integridad es el SHA-256 de referencia, monto, moneda y secreto, como lo documenta Wompi | `PropiedadesTest` la calcula aparte en 5.000 casos al azar. |
| Un cuerpo dañado o inventado nunca tumba la verificación: `isValid` solo responde verdadero o falso, y `verify` solo lanza `InvalidEventException` | `PropiedadesTest` prueba 20.000 cuerpos: texto al azar, eventos válidos con cambios al azar y JSON anidado hasta 5.000 niveles. |
| La cobertura se mide en cada módulo | `core` y `spring-boot-starter` tienen cada uno su informe de JaCoCo. |
| Funciona en Java 17 y 21 | CI compila y corre todas las pruebas en ambas versiones en cada cambio. |
| La cobertura no baja | JaCoCo mide líneas y ramas cubiertas; el build falla si quedan por debajo del piso fijado en `pom.xml`. La cifra de cada ejecución aparece en el resumen del job de CI. |
| Los casos conocidos dan el resultado esperado | 31 pruebas de ejemplo con valores escritos a mano. |

No cubren: CI no llama a la API real de Wompi; las consultas de transacciones se prueban contra un servidor local que imita la API.

## Seguridad

[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/cristianamad0/wompi-java/badge)](https://scorecard.dev/viewer/?uri=github.com/cristianamad0/wompi-java)

Cada semana y en cada cambio a `main`, [OpenSSF Scorecard](https://scorecard.dev) revisa las prácticas de seguridad del repositorio: permisos de los workflows, acciones fijadas, dependencias al día y política de seguridad, entre otras. El detalle queda en la pestaña *Security* de GitHub.

Además, [CodeQL](https://codeql.github.com) revisa el código y los workflows en cada pull request, las acciones están fijadas por SHA y [SECURITY.md](SECURITY.md) explica cómo reportar una vulnerabilidad.

## Contribuir

Mira [CONTRIBUTING.md](CONTRIBUTING.md). Ideas: links de pago (`/payment_links`), consulta de transacciones por referencia con llave privada, eventos de Nequi, soporte para Spring WebFlux.

El repositorio tiene dos módulos: `core` (artifact `wompi-java`, sin dependencias) y `spring-boot-starter` (artifact `wompi-spring-boot-starter`).

Para reportar un problema de seguridad, lee [SECURITY.md](SECURITY.md).

## Licencia

[MIT](LICENSE)

---

## English

Unofficial, dependency-free Java 17+ tools for Wompi Colombia: signed Web Checkout links (integrity signature, with optional expiration), webhook event verification (SHA-256 checksum) and transaction lookup with the JDK HTTP client. Not affiliated with Wompi. Full documentation in English: [README.en.md](README.en.md).

What is tested: property-based tests over thousands of random inputs (fixed seed, so any failure can be replayed), plus example tests; CI on Java 17 and 21; a JaCoCo line and branch coverage floor that fails the build if coverage drops. Details in the Spanish table above.
