package io.github.cristianamad0.wompi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de propiedades: eventos firmados, firmas de integridad y cuerpos dañados o inventados,
 * generados al azar con una semilla fija para que cualquier falla se pueda repetir.
 */
class PropiedadesTest {

  private static final long SEMILLA = 20261218L;
  private static final int CASOS = 5_000;
  private static final String SECRETO = "test_events_secreto-de-prueba";
  private static final String[] ESTADOS = {"APPROVED", "DECLINED", "VOIDED", "ERROR", "PENDING"};
  private static final WompiEventVerifier VERIFICADOR = new WompiEventVerifier(SECRETO);

  private static String sha256(String texto) throws Exception {
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    return HexFormat.of().formatHex(digest.digest(texto.getBytes(StandardCharsets.UTF_8)));
  }

  private static String evento(String id, String estado, long centavos, long marca, String checksum) {
    return "{\"event\":\"transaction.updated\",\"data\":{\"transaction\":{\"id\":\"" + id
        + "\",\"status\":\"" + estado + "\",\"amount_in_cents\":" + centavos
        + "}},\"environment\":\"test\",\"signature\":{\"properties\":"
        + "[\"transaction.id\",\"transaction.status\",\"transaction.amount_in_cents\"],"
        + "\"checksum\":\"" + checksum + "\"},\"timestamp\":" + marca
        + ",\"sent_at\":\"2026-12-18T12:00:00.000Z\"}";
  }

  private static String firma(String id, String estado, long centavos, long marca) throws Exception {
    return sha256(id + estado + centavos + marca + SECRETO);
  }

  @Test
  void unEventoBienFirmadoSeAceptaYCualquierCambioFirmadoSeRechaza() throws Exception {
    SplittableRandom azar = new SplittableRandom(SEMILLA);
    for (int i = 0; i < CASOS; i++) {
      String id = azar.nextInt(10_000, 99_999) + "-" + azar.nextLong(1_000_000_000L, 9_999_999_999L) + "-" + azar.nextInt(10_000, 99_999);
      String estado = ESTADOS[azar.nextInt(ESTADOS.length)];
      long centavos = azar.nextLong(100, 100_000_000_000L);
      long marca = azar.nextLong(1_500_000_000L, 2_000_000_000L);
      String checksum = firma(id, estado, centavos, marca);

      WompiEvent recibido = VERIFICADOR.verify(evento(id, estado, centavos, marca, checksum));
      assertEquals(marca, recibido.timestamp());
      assertTrue(VERIFICADOR.isValid(evento(id, estado, centavos, marca, checksum.toUpperCase()), null));

      String otroEstado = ESTADOS[(Arrays.asList(ESTADOS).indexOf(estado) + 1 + azar.nextInt(ESTADOS.length - 1)) % ESTADOS.length];
      assertFalse(VERIFICADOR.isValid(evento(id, otroEstado, centavos, marca, checksum), null), () -> "estado cambiado de " + estado + " a " + otroEstado);
      assertFalse(VERIFICADOR.isValid(evento(id, estado, centavos + 1, marca, checksum), null), "monto cambiado");
      assertFalse(VERIFICADOR.isValid(evento(id, estado, centavos, marca + 1, checksum), null), "marca de tiempo cambiada");
      int posicion = azar.nextInt(checksum.length());
      char original = checksum.charAt(posicion);
      char cambiado = "0123456789abcdef".charAt((Character.digit(original, 16) + 1 + azar.nextInt(15)) % 16);
      String checksumDanado = checksum.substring(0, posicion) + cambiado + checksum.substring(posicion + 1);
      assertFalse(VERIFICADOR.isValid(evento(id, estado, centavos, marca, checksumDanado), null), "checksum dañado");
      assertFalse(new WompiEventVerifier(SECRETO + "x").isValid(evento(id, estado, centavos, marca, checksum), null), "otro secreto");
    }
  }

  @Test
  void laFirmaDeIntegridadEsElSha256DeLaDocumentacion() throws Exception {
    SplittableRandom azar = new SplittableRandom(SEMILLA + 1);
    for (int i = 0; i < CASOS; i++) {
      String referencia = "pedido-" + azar.nextLong(1, Long.MAX_VALUE);
      long centavos = azar.nextLong(100, 100_000_000_000L);
      String secreto = "test_integrity_" + azar.nextInt();
      assertEquals(sha256(referencia + centavos + "COP" + secreto), WompiSignatures.integrity(referencia, centavos, "COP", secreto));
    }
  }

  @Test
  void unCuerpoDanadoOInventadoSoloDaFalsoNuncaUnError() throws Exception {
    SplittableRandom azar = new SplittableRandom(SEMILLA + 2);
    String piezas = "{}[]\":,.-+0123456789eEtrufalsn\\u \t\nabcxyzé😀";
    String valido = evento("1-2-3", "APPROVED", 150000, 1_766_000_000L, firma("1-2-3", "APPROVED", 150000, 1_766_000_000L));
    for (int i = 0; i < CASOS * 4; i++) {
      String cuerpo;
      switch (azar.nextInt(3)) {
        case 0 -> {
          StringBuilder texto = new StringBuilder();
          int largo = azar.nextInt(0, 200);
          for (int c = 0; c < largo; c++) {
            texto.appendCodePoint(piezas.codePointAt(piezas.offsetByCodePoints(0, azar.nextInt(piezas.codePointCount(0, piezas.length())))));
          }
          cuerpo = texto.toString();
        }
        case 1 -> {
          StringBuilder texto = new StringBuilder(valido);
          for (int cambios = azar.nextInt(1, 6); cambios > 0 && texto.length() > 0; cambios--) {
            int en = azar.nextInt(texto.length());
            switch (azar.nextInt(3)) {
              case 0 -> texto.deleteCharAt(en);
              case 1 -> texto.insert(en, piezas.charAt(azar.nextInt(piezas.length())));
              default -> texto.setCharAt(en, piezas.charAt(azar.nextInt(piezas.length())));
            }
          }
          cuerpo = texto.toString();
        }
        default -> {
          int profundidad = azar.nextInt(1, 5_000);
          cuerpo = "{\"data\":" + "[".repeat(profundidad) + "]".repeat(azar.nextInt(0, profundidad + 1));
        }
      }
      String probado = cuerpo;
      try {
        VERIFICADOR.isValid(probado, azar.nextBoolean() ? null : "abc");
      } catch (RuntimeException | StackOverflowError e) {
        fail("isValid lanzó " + e + " con: " + probado);
      }
      try {
        VERIFICADOR.verify(probado);
      } catch (InvalidEventException e) {
        // esperado
      } catch (RuntimeException | StackOverflowError e) {
        fail("verify lanzó " + e + " en vez de InvalidEventException con: " + probado);
      }
    }
  }
}
