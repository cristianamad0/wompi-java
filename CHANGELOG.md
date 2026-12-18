# Changelog

## Sin publicar

- Pruebas de propiedades con miles de casos al azar y semilla fija, piso de cobertura que hace fallar el build si baja, y una tabla de promesas y cómo se comprueban en el README. No cambia el código publicado.
- El starter se compila y se prueba contra Spring Boot 3.5.16 (antes 3.5.0), que trae las correcciones de seguridad publicadas desde entonces. Si tu aplicación usa el parent o el BOM de Spring Boot, sigue con la versión que declara.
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
