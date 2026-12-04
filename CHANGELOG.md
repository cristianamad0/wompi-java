# Changelog

## 0.1.0

Primera versión.

- `WompiCheckout`: links de Web Checkout firmados, con datos del cliente, impuestos y expiración opcionales.
- `WompiEventVerifier`: verificación del checksum de eventos (cuerpo o header `X-Event-Checksum`).
- `WompiClient`: consulta de transacciones por id.
- `WompiSignatures`: firma de integridad y checksum de eventos.
- `wompi-spring-boot-starter`: autoconfiguración con propiedades `wompi.*`, `WompiCheckoutFactory` y webhook opcional que publica `WompiEvent` como evento de Spring.
