# Changelog

## Sin publicar

- README completo en inglés ([README.en.md](README.en.md)), enlazado desde el README en español.

## 0.1.1

- `WompiEventVerifier`: los mensajes de error ya no repiten saltos de línea ni texto largo del cuerpo del evento, para que un evento falso no pueda escribir líneas inventadas en los logs (el webhook del starter registra esos mensajes).

## 0.1.0

Primera versión.

- `WompiCheckout`: links de Web Checkout firmados, con datos del cliente, impuestos y expiración opcionales.
- `WompiEventVerifier`: verificación del checksum de eventos (cuerpo o header `X-Event-Checksum`).
- `WompiClient`: consulta de transacciones por id.
- `WompiSignatures`: firma de integridad y checksum de eventos.
- `wompi-spring-boot-starter`: autoconfiguración con propiedades `wompi.*`, `WompiCheckoutFactory` y webhook opcional que publica `WompiEvent` como evento de Spring.
